package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * USSD session engine — rewritten clean from DEX classes3.
 * Coordinates dialing, accessibility popup handling, step sequence and result.
 */
public final class UssdSession {
    public static final UssdSession INSTANCE = new UssdSession();

    public enum State {
        IDLE, RUNNING, MENU_DETECTED, WAITING_CARRIER, COMPLETED, SUCCESS, FAILED, UNKNOWN, CANCELLED
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private State state = State.IDLE;
    private String code = "";
    private int slot = 0;
    private List<UssdStep> steps = new ArrayList<>();
    private int stepIndex = 0;
    private String transport = "CUSTOM";
    private String jobId = null;
    private boolean requireCarrierFinal = false;
    private String lastContent = "";
    private String error = null;
    private long startedAt = 0L;
    private long finishedAt = 0L;
    private String lastActionContent = "";
    private boolean stepInFlight = false;
    private long lastScreenAt = 0L;
    private boolean stockMode = false;
    private int stockTotal = 0, stockCurrent = 0, stockStage = 0;
    private String stockTarget = "", stockNumber = "";
    private final List<String> stockResults = new ArrayList<>();
    private final ClientesMbSessionGuard sessionGuard = ClientesMbSessionGuard.INSTANCE;
    private final UssdFlowGate flowGate = UssdFlowGate.INSTANCE;
    private final UssdCompletionTracker completionTracker = UssdCompletionTracker.INSTANCE;

    private UssdSession() {}

    public final synchronized boolean active() {
        return state == State.RUNNING || state == State.MENU_DETECTED || state == State.WAITING_CARRIER;
    }

    /** Clears only a genuinely stale session; never interrupts a live USSD flow. */
    public final synchronized boolean releaseStale(long maxAgeMs) {
        if (!active()) return true;
        if (startedAt > 0L && System.currentTimeMillis() - startedAt > maxAgeMs) {
            finish(State.FAILED, "Sessão USSD anterior presa/expirada. Foi libertada; pode tentar novamente.");
            return true;
        }
        return false;
    }

    public final synchronized void restoreInterrupted(Context app) {
        try {
            Map<String, Object> saved = UssdStorage.INSTANCE.toMap(
                new org.json.JSONObject(
                    UssdStorage.INSTANCE.prefs(app).getString("session", "{}")
                )
            );
            Object st = saved.get("state");
            if (st != null) {
                String s = String.valueOf(st);
                if ("RUNNING".equals(s) || "MENU_DETECTED".equals(s) || "WAITING_CARRIER".equals(s)) {
                    // mark failed on restore — device rebooted mid-session
                    state = State.FAILED;
                    error = "Sessão interrompida";
                    finishedAt = System.currentTimeMillis();
                    persist(app, true);
                }
            }
        } catch (Exception ignored) {}
    }

    public final synchronized Map<String, Object> start(
            Context app, String requestedCode, int slotIndex, List<UssdStep> requestedSteps,
            String requestedTransport, String remoteJobId, boolean requireCarrierFinal) {
        return start(app, requestedCode, slotIndex, requestedSteps, requestedTransport,
            remoteJobId, requireCarrierFinal, null, null, null);
    }

    public final synchronized Map<String, Object> start(
            Context app, String requestedCode, int slotIndex, List<UssdStep> requestedSteps,
            String requestedTransport, String remoteJobId, boolean requireCarrierFinal,
            String receiptMode, String balanceLabel, String balanceUnit) {
        if (active()) {
            Map<String, Object> rej = new HashMap<>();
            rej.put("state", "FAILED");
            rej.put("error", "Já existe uma sessão activa");
            return rej;
        }
        if (requestedCode == null || requestedCode.trim().isEmpty()) {
            Map<String, Object> rej = new HashMap<>();
            rej.put("state", "FAILED");
            rej.put("error", "Código USSD em falta");
            return rej;
        }
        if (app.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Map<String, Object> rej = new HashMap<>();
            rej.put("state", "FAILED");
            rej.put("error", "Sem permissão CALL_PHONE");
            return rej;
        }

        this.currentContext = app.getApplicationContext();
        this.code = requestedCode.trim();
        this.slot = Math.max(0, slotIndex);
        this.steps = requestedSteps != null ? new ArrayList<>(requestedSteps) : new ArrayList<>();
        this.stepIndex = 0;
        this.transport = requestedTransport != null ? requestedTransport : "CUSTOM";
        this.jobId = remoteJobId;
        this.requireCarrierFinal = requireCarrierFinal;
        this.lastContent = "";
        this.lastActionContent = "";
        this.stepInFlight = false;
        this.lastScreenAt = 0L;
        this.stockMode = false;
        this.stockResults.clear();
        this.error = null;
        this.balanceMbRead = -1;
        this.startedAt = System.currentTimeMillis();
        this.finishedAt = 0L;
        this.state = State.RUNNING;
        completionTracker.reset();
        sessionGuard.begin(this.transport, "DIAL");

        persist(app, true);
        dial(app, this.code, this.slot);

        // arm timeout
        main.postDelayed(this::timeoutIfNeeded, ClientesMbTransferPolicy.STEP_TIMEOUT_MS * 3);

        return snapshot();
    }

    private void dial(Context app, String ussdCode, int simSlot) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23
                    && app.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                synchronized (this) {
                    state = State.FAILED;
                    error = "Permissao CALL_PHONE nao concedida";
                    finishedAt = System.currentTimeMillis();
                    persist(app, true);
                }
                return;
            }
            String encoded = ussdCode.replace("#", Uri.encode("#"));
            Intent intent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + encoded));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            int slot = Math.max(0, simSlot);
            intent.putExtra("com.android.phone.extra.slot", slot);
            intent.putExtra("slot", slot);
            intent.putExtra("simSlot", slot);
            // PhoneAccountHandle correcto (se disponível); nunca passar int como handle
            try {
                android.telecom.TelecomManager tm =
                        (android.telecom.TelecomManager) app.getSystemService(Context.TELECOM_SERVICE);
                if (tm != null) {
                    java.util.List<android.telecom.PhoneAccountHandle> accounts = null;
                    try { accounts = tm.getCallCapablePhoneAccounts(); } catch (SecurityException ignored) {}
                    if (accounts != null && !accounts.isEmpty()) {
                        int idx = slot < accounts.size() ? slot : 0;
                        intent.putExtra(
                                android.telecom.TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE,
                                accounts.get(idx)
                        );
                    }
                }
            } catch (Throwable ignored) {}
            app.startActivity(intent);
        } catch (Exception e) {
            synchronized (this) {
                state = State.FAILED;
                error = "Falha ao marcar: " + e.getClass().getSimpleName() + " " + e.getMessage();
                finishedAt = System.currentTimeMillis();
                persist(app, true);
            }
        }
    }

    public final synchronized void onPopup(UssdPopup current) {
        if (!active() || current == null) return;
        String content = current.getContent() == null ? "" : current.getContent().trim();
        if (content.isEmpty()) return;
        lastContent = content;
        lastScreenAt = System.currentTimeMillis();
        completionTracker.observe(content);
        // Final carrier dialogs are read first, then dismissed automatically.
        // This runs before the flow-specific handlers so error/success popups with
        // only an OK button cannot leave the session locked.
        if (!current.getHasInput() && isCarrierFinal(content)) {
            handleCarrierFinal(content, stockMode);
            return;
        }
        if (stockMode) { handleStockPopup(current, content); return; }
        if ("CREDIT_PRECHECK".equalsIgnoreCase(transport)) { handleCreditPrecheck(current, content); return; }
        if ("BALANCE".equalsIgnoreCase(transport)) { handleBalancePopup(current, content); return; }
        lastContent = content;
        lastScreenAt = System.currentTimeMillis();
        completionTracker.observe(content);

        // Ignore the same accessibility snapshot after an action. A new menu/screen
        // must arrive before the next value can be entered.
        if (stepInFlight || content.equals(lastActionContent)) return;

        if ("TRANSFER".equalsIgnoreCase(transport) && stepIndex == 2) {
            String normalized = content.toLowerCase(java.util.Locale.ROOT);
            if (normalized.contains("saldo de dados") || normalized.contains("quantos megas") || normalized.contains("quantidade de mb")) {
                int available = extractBalanceMb(content);
                int requested = -1;
                try { requested = Integer.parseInt(steps.get(2).getInput().replaceAll("\\D", "")); } catch (Exception ignored) {}
                if (available < 0) { finish(State.FAILED, "Não foi possível ler o saldo real de MB apresentado pela operadora. Nenhum valor foi enviado."); return; }
                if (requested < 0 || available < requested) { finish(State.FAILED, "Saldo insuficiente. Disponível: " + available + " MB; solicitado: " + requested + " MB."); return; }
            }
        }

        if (stepIndex < steps.size()) {
            UssdStep step = steps.get(stepIndex);
            String expected = step.getExpect();
            if (expected != null && !expected.trim().isEmpty() && !matchesAny(content, expected)) {
                return; // screen is not the expected carrier prompt; never type blindly
            }
            UssdAccessibilityService svc = UssdAccessibilityService.instance;
            if (svc == null) return;
            String input = step.getInput();
            if (input == null || input.trim().isEmpty()) { finish(State.FAILED, "Passo USSD " + (stepIndex + 1) + " sem valor."); return; }
            boolean hasInput = current.getHasInput();
            boolean submitted = false;
            if (hasInput) {
                submitted = svc.setInputText(input);
                if (submitted) {
                    stepInFlight = true;
                    final int sentIndex = stepIndex;
                    main.postDelayed(() -> {
                        synchronized (UssdSession.this) {
                            UssdAccessibilityService activeService = UssdAccessibilityService.instance;
                            boolean ok = activeService != null && activeService.clickByText("Enviar");
                            if (!ok && activeService != null) ok = activeService.clickByText("Send");
                            if (!ok && activeService != null) ok = activeService.clickByText("OK");
                            if (!ok && activeService != null) ok = activeService.clickByText("Ok");
                            if (!ok && activeService != null) ok = activeService.clickByText("enviar");
                            if (ok && stepIndex == sentIndex) {
                                lastActionContent = content;
                                stepIndex++;
                                sessionGuard.advance("STEP_" + stepIndex);
                            } else if (!ok) {
                                finish(State.FAILED, "O valor foi preenchido, mas não foi possível confirmar com OK/Enviar. Operação interrompida.");
                            }
                            stepInFlight = false;
                        }
                    }, 180L);
                    return;
                }
            }
            // Some operator menus expose clickable option rows instead of an edit box.
            if (!hasInput && flowGate.isMenu(content) && svc.clickByText(input)) {
                lastActionContent = content;
                stepIndex++;
                sessionGuard.advance("STEP_" + stepIndex);
                return;
            }
            return;
        }

        CarrierOutcome outcome = UssdCarrierConfirmation.INSTANCE.classify(content);
        if (outcome == CarrierOutcome.SUCCESS) finish(State.SUCCESS, null);
        else if (outcome == CarrierOutcome.FAILURE) finish(State.FAILED, content);
        else if (requireCarrierFinal) state = State.WAITING_CARRIER;
        else finish(State.COMPLETED, null);
    }

    private void handleBalancePopup(UssdPopup popup, String content) {
        // A consulta de MB deve ler o saldo e fechar o diálogo sem aceitar ofertas.
        if (stepIndex < steps.size()) {
            // Deixa o fluxo de passos (7 -> 2) seguir pelo handler normal.
            lastContent = content;
            if (stepInFlight || content.equals(lastActionContent)) return;
            UssdStep step = steps.get(stepIndex);
            String expected = step.getExpect();
            if (expected != null && !expected.trim().isEmpty() && !matchesAny(content, expected)) return;
            UssdAccessibilityService svc = UssdAccessibilityService.instance;
            if (svc == null) return;
            if (popup.getHasInput()) {
                if (!svc.setInputText(step.getInput())) return;
                stepInFlight = true;
                final int sentIndex = stepIndex;
                main.postDelayed(() -> {
                    synchronized (UssdSession.this) {
                        UssdAccessibilityService active = UssdAccessibilityService.instance;
                        boolean ok = active != null && (active.clickByText("Enviar") || active.clickByText("Send") || active.clickByText("OK") || active.clickByText("Ok"));
                        if (ok && stepIndex == sentIndex) { lastActionContent = content; stepIndex++; }
                        else if (!ok) finish(State.FAILED, "Não foi possível confirmar o passo da consulta de saldo.");
                        stepInFlight = false;
                    }
                }, 180L);
            } else if (svc.clickByText(step.getInput())) {
                lastActionContent = content; stepIndex++;
            }
            return;
        }

        int parsed = extractBalanceMb(content);
        if (parsed >= 0) balanceMbRead = parsed;
        if (balanceMbRead < 0) return;
        UssdAccessibilityService svc = UssdAccessibilityService.instance;
        if (svc == null) return;
        boolean closed = svc.clickByText("CANCELAR") || svc.clickByText("Cancelar")
            || svc.clickByText("CANCEL") || svc.clickByText("Cancel");
        if (!closed && !popup.getHasInput()) {
            closed = svc.clickByText("OK") || svc.clickByText("Ok") || svc.clickByText("Fechar");
        }
        if (closed) finish(State.SUCCESS, "Saldo MB: " + balanceMbRead + " MB");
    }

    private boolean matchesAny(String content, String expected) {
        String normalized = content.toLowerCase(java.util.Locale.ROOT);
        for (String token : expected.toLowerCase(java.util.Locale.ROOT).split("\\|")) {
            if (!token.trim().isEmpty() && normalized.contains(token.trim())) return true;
        }
        return false;
    }

    public final synchronized Map<String, Object> startCreditTransfer(Context app, String valueMt, String number, int sim) {
        return startCreditTransfer(app, valueMt, number, sim, "manual-credit-" + System.currentTimeMillis());
    }

    /** Remote credit entry point: preserves the original balance precheck and menu timing. */
    public final synchronized Map<String, Object> startCreditTransfer(Context app, String valueMt, String number, int sim, String remoteJobId) {
        releaseStale(120000L);
        if (active()) throw new IllegalStateException("Já existe uma sessão USSD em execução. Aguarde terminar.");
        if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2.");
        if (app.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != android.content.pm.PackageManager.PERMISSION_GRANTED) throw new IllegalStateException("Sem permissão para iniciar USSD (CALL_PHONE).");
        String cleanNumber = number == null ? "" : number.replaceAll("\\D", "");
        if (!cleanNumber.matches("^(84|85)\\d{7}$")) throw new IllegalArgumentException("Número de destino inválido para transferência de crédito.");
        double amount;
        try { amount = Double.parseDouble(valueMt == null ? "" : valueMt.trim().replace(',', '.')); }
        catch (Exception e) { throw new IllegalArgumentException("Valor de crédito inválido."); }
        if (amount <= 0d) throw new IllegalArgumentException("O valor de crédito deve ser superior a zero.");
        this.currentContext = app.getApplicationContext();
        this.creditAmount = amount;
        this.creditDestination = cleanNumber;
        this.stockMode = false;
        this.code = "*100#"; this.slot = sim - 1; this.steps = new ArrayList<>(); this.stepIndex = 0;
        this.transport = "CREDIT_PRECHECK"; this.jobId = remoteJobId == null || remoteJobId.trim().isEmpty() ? "manual-credit-" + System.currentTimeMillis() : remoteJobId; this.requireCarrierFinal = false;
        this.lastContent = ""; this.lastActionContent = ""; this.stepInFlight = false; this.error = null;
        this.startedAt = System.currentTimeMillis(); this.finishedAt = 0L; this.state = State.RUNNING;
        completionTracker.reset(); sessionGuard.begin(this.transport, "CREDIT_BALANCE"); persist(app, true);
        dial(app, "*100#", this.slot);
        main.postDelayed(this::timeoutIfNeeded, ClientesMbTransferPolicy.STEP_TIMEOUT_MS * 4);
        return snapshot();
    }

    private void handleCreditPrecheck(UssdPopup popup, String content) {
        lastContent = content;
        lastScreenAt = System.currentTimeMillis();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)saldo\\s*:\\s*([0-9]+(?:[.,][0-9]+)?)").matcher(content);
        if (!m.find()) return;
        double available;
        try { available = Double.parseDouble(m.group(1).replace(',', '.')); } catch (Exception e) { finish(State.FAILED, "Não foi possível interpretar o saldo de crédito apresentado pela operadora."); return; }
        creditBalanceRead = available;
        // The *100# balance popup may contain an upsell (SoPraTi). Close it
        // with CANCELAR, never submit/accept its offer. Keep the exact balance.
        if (popup.getHasInput() || content.toLowerCase(java.util.Locale.ROOT).contains("rejeitar") || content.toLowerCase(java.util.Locale.ROOT).contains("aceitar")) {
            UssdAccessibilityService svc = UssdAccessibilityService.instance;
            if (svc == null) return;
            boolean closed = svc.clickByText("CANCELAR") || svc.clickByText("Cancelar") || svc.clickByText("CANCEL") || svc.clickByText("Cancel");
            if (!closed) return;
        } else {
            UssdAccessibilityService svc = UssdAccessibilityService.instance;
            if (svc == null || !(svc.clickByText("OK") || svc.clickByText("Ok"))) return;
        }
        if (available < creditAmount) { finish(State.FAILED, "Saldo de crédito insuficiente: " + available + " MT disponíveis; solicitado " + creditAmount + " MT."); return; }
        steps = new ArrayList<>();
        steps.add(new UssdStep("11", "super jackpot|menu principal"));
        steps.add(new UssdStep("4", "transferir credito|transferir crédito"));
        steps.add(new UssdStep(String.format(java.util.Locale.US, "%.2f", creditAmount).replaceAll("\\.?0+$", "") + " " + creditDestination, "introduz valor|introduza valor|valor e numero|valor e número"));
        stepIndex = 0; transport = "CREDIT"; code = "*111#"; lastActionContent = ""; requireCarrierFinal = true;
        sessionGuard.advance("CREDIT_MENU");
        main.postDelayed(() -> { synchronized (UssdSession.this) { if (active() && "CREDIT".equalsIgnoreCase(transport)) dial(currentContext, code, slot); } }, 350L);
    }

    public final synchronized Map<String, Object> startStock(Context app, int repetitions, String targetValue, int sim) {
        return startStock(app, repetitions, targetValue, sim, "stock-" + System.currentTimeMillis());
    }

    /** Remote STOCK entry point keeps the server order ID in the session/report. */
    public final synchronized Map<String, Object> startStock(Context app, int repetitions, String targetValue, int sim, String remoteJobId) {
        if (repetitions < 1 || repetitions > 100) throw new IllegalArgumentException("Repetições devem estar entre 1 e 100.");
        if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2.");
        String target = targetValue == null ? "" : targetValue.trim();
        if (target.isEmpty() || !target.matches("[0-9]{1,8}")) throw new IllegalArgumentException("Valor de stock inválido.");
        releaseStale(120000L);
        if (active()) throw new IllegalStateException("Já existe uma sessão USSD em execução. Aguarde terminar.");
        if (app.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != android.content.pm.PackageManager.PERMISSION_GRANTED) throw new IllegalStateException("Sem permissão para iniciar USSD (CALL_PHONE).");
        this.currentContext = app.getApplicationContext();
        this.stockMode = true; this.stockTotal = repetitions; this.stockCurrent = 1; this.stockStage = 0;
        this.stockTarget = target; this.stockNumber = ""; this.stockResults.clear();
        this.code = "*109#"; this.slot = sim - 1; this.steps = new ArrayList<>(); this.stepIndex = 0;
        this.transport = "STOCK"; this.jobId = remoteJobId == null || remoteJobId.trim().isEmpty() ? "stock-" + System.currentTimeMillis() : remoteJobId; this.requireCarrierFinal = true;
        this.lastContent = ""; this.lastActionContent = ""; this.stepInFlight = false; this.error = null;
        this.startedAt = System.currentTimeMillis(); this.finishedAt = 0L; this.state = State.RUNNING;
        completionTracker.reset(); sessionGuard.begin(this.transport, "STOCK_1_DIAL"); persist(app, true);
        dial(app, this.code, this.slot); armStockAttemptTimeout();
        main.postDelayed(this::timeoutIfNeeded, ClientesMbTransferPolicy.STEP_TIMEOUT_MS * Math.max(4, repetitions * 4));
        return snapshot();
    }

    /** Backward-compatible remote-agent overload. Destination is deliberately ignored. */
    public final synchronized Map<String, Object> startStock(Context app, int repetitions, String targetValue, String ignoredNumber, int sim) {
        return startStock(app, repetitions, targetValue, sim);
    }

    private void armStockAttemptTimeout() {
        if (stockAttemptTimeout != null) main.removeCallbacks(stockAttemptTimeout);
        stockAttemptTimeout = () -> { synchronized (UssdSession.this) { if (stockMode && active()) failStockAttempt("Timeout: a tela USSD esperada não chegou nesta repetição."); } };
        main.postDelayed(stockAttemptTimeout, 90000L);
    }

    private void handleStockPopup(UssdPopup popup, String content) {
        lastContent = content; lastScreenAt = System.currentTimeMillis();
        if (stepInFlight || content.equals(lastActionContent)) return;
        UssdAccessibilityService svc = UssdAccessibilityService.instance;
        if (svc == null) return;
        // Exact operator sequence after *109#: 2 -> 3 -> 3 -> 2.
        String[] sequence = new String[] {"2", "3", "3", "2"};
        if (stockStage >= 0 && stockStage < sequence.length) {
            if (!popup.getHasInput()) return;
            submitStockValue(svc, sequence[stockStage], stockStage + 1, content);
            return;
        }
        if (stockStage == 4) {
            CarrierOutcome outcome = UssdCarrierConfirmation.INSTANCE.classify(content);
            if (outcome == CarrierOutcome.SUCCESS) finishStockAttempt(true, content);
            else if (outcome == CarrierOutcome.FAILURE) finishStockAttempt(false, content);
            else if (!popup.getHasInput() && (svc.clickByText("OK") || svc.clickByText("Ok"))) {
                finishStockAttempt(!isFailureText(content), content);
            }
        }
    }

    private void submitStockValue(UssdAccessibilityService svc, String value, int nextStage, String screen) {
        if (!svc.setInputText(value)) return;
        stepInFlight = true;
        main.postDelayed(() -> {
            synchronized (UssdSession.this) {
                UssdAccessibilityService activeService = UssdAccessibilityService.instance;
                boolean ok = activeService != null && (activeService.clickByText("Enviar") || activeService.clickByText("Send") || activeService.clickByText("OK") || activeService.clickByText("Ok"));
                if (!ok) { stepInFlight = false; failStockAttempt("Não foi possível confirmar o valor com OK/Enviar."); return; }
                lastActionContent = screen; stockStage = nextStage; stepInFlight = false;
                sessionGuard.advance("STOCK_" + stockStage);
            }
        }, 180L);
    }

    private void failStockAttempt(String reason) { finishStockAttempt(false, reason); }

    private void finishStockAttempt(boolean success, String reason) {
        if (stockAttemptTimeout != null) main.removeCallbacks(stockAttemptTimeout);
        stockResults.add("Repetição " + stockCurrent + "/" + stockTotal + ": " + (success ? "OK" : "FALHOU — " + reason));
        if (stockCurrent >= stockTotal) {
            stockMode = false;
            StringBuilder summaryBuilder = new StringBuilder();
            for (String item : stockResults) { if (summaryBuilder.length() > 0) summaryBuilder.append('\n'); summaryBuilder.append(item); }
            finish(successCount() > 0 ? State.COMPLETED : State.FAILED, summaryBuilder.toString());
            return;
        }
        stockCurrent++; stockStage = 0; lastActionContent = ""; lastContent = ""; stepInFlight = false;
        sessionGuard.advance("STOCK_" + stockCurrent + "_DIAL");
        main.postDelayed(() -> {
            synchronized (UssdSession.this) {
                if (!active()) return;
                try { dial(currentContext, "*109#", slot); armStockAttemptTimeout(); } catch (Exception e) { finishStockAttempt(false, "Falha ao reiniciar *109#: " + e.getMessage()); }
            }
        }, 700L);
    }

    private boolean isFailureText(String content) {
        String n = content == null ? "" : content.toLowerCase(java.util.Locale.ROOT);
        return n.contains("sem sucesso") || n.contains("falhou") || n.contains("falha")
            || n.contains("erro") || n.contains("insuficiente") || n.contains("inválido")
            || n.contains("invalido") || n.contains("não podes") || n.contains("nao podes")
            || n.contains("não permitido") || n.contains("nao permitido");
    }

    private boolean isCarrierFinal(String content) {
        CarrierOutcome outcome = UssdCarrierConfirmation.INSTANCE.classify(content);
        String n = content.toLowerCase(java.util.Locale.ROOT);
        return outcome == CarrierOutcome.SUCCESS || outcome == CarrierOutcome.FAILURE || isFailureText(content)
            || n.contains("pedido efectuado") || n.contains("pedido efetuado");
    }

    private void handleCarrierFinal(String fullMessage, boolean isStock) {
        lastContent = fullMessage;
        CarrierOutcome outcome = UssdCarrierConfirmation.INSTANCE.classify(fullMessage);
        boolean success = outcome == CarrierOutcome.SUCCESS && !isFailureText(fullMessage);
        UssdAccessibilityService svc = UssdAccessibilityService.instance;
        if (svc == null) return;
        // Store full operator text before dismissing. The session snapshot is the
        // source consumed by the UI and remote agent.
        error = success ? null : fullMessage;
        if (stepInFlight) return;
        stepInFlight = true;
        main.postDelayed(() -> {
            synchronized (UssdSession.this) {
                UssdAccessibilityService activeService = UssdAccessibilityService.instance;
                boolean closed = activeService != null && (activeService.clickByText("OK") || activeService.clickByText("Ok"));
                stepInFlight = false;
                if (!closed) return;
                if (isStock && stockMode) finishStockAttempt(success, fullMessage);
                else finish(success ? State.SUCCESS : State.FAILED, success ? null : fullMessage);
            }
        }, 180L);
    }

    private int successCount() { int count = 0; for (String r : stockResults) if (r.contains(": OK")) count++; return count; }
    private Context currentContext;
    private double creditAmount = 0d;
    private double creditBalanceRead = -1d;
    private int balanceMbRead = -1;
    private String creditDestination = "";
    private Runnable stockAttemptTimeout;

    private int extractBalanceMb(String text) {
        if (text == null) return -1;
        for (String line : text.split("\\n")) {
            String low = line.toLowerCase(java.util.Locale.ROOT);
            if (!low.contains("mb")) continue;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9][0-9 .]*)\\s*mb", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(low);
            if (m.find()) {
                try { return Integer.parseInt(m.group(1).replaceAll("[^0-9]", "")); }
                catch (Exception ignored) {}
            }
        }
        return -1;
    }

    public final synchronized Map<String, Object> cancel() {
        return finish(State.CANCELLED, "Cancelado");
    }

    public final synchronized Map<String, Object> finish(State s, String err) {
        if (s != null) state = s;
        if (err != null) error = err;
        finishedAt = System.currentTimeMillis();
        if (stockAttemptTimeout != null) { main.removeCallbacks(stockAttemptTimeout); stockAttemptTimeout = null; }
        stockMode = false;
        stepInFlight = false;
        sessionGuard.clear();
        if (currentContext != null) {
            if ("BALANCE".equalsIgnoreCase(transport) && state == State.SUCCESS && balanceMbRead >= 0) {
                try { MozUssdFacade.setBalance(currentContext, slot + 1, String.valueOf(balanceMbRead) + " MB"); } catch (Throwable ignored) {}
            }
            persist(currentContext, true);
        }
        return snapshot();
    }

    private synchronized void timeoutIfNeeded() {
        if (active()) {
            finish(State.FAILED, "Timeout USSD");
        }
    }

    public final synchronized Map<String, Object> snapshot() {
        Map<String, Object> m = new HashMap<>();
        m.put("state", state.name());
        m.put("code", code);
        m.put("slot", slot);
        m.put("stepIndex", stepIndex);
        m.put("stepsTotal", steps.size());
        m.put("transport", transport);
        m.put("jobId", jobId);
        m.put("lastContent", lastContent);
        m.put("error", error);
        m.put("startedAt", startedAt);
        m.put("finishedAt", finishedAt);
        m.put("creditBalance", creditBalanceRead);
        m.put("balanceMB", balanceMbRead);
        m.put("active", active());
        if (stockMode || "STOCK".equalsIgnoreCase(transport)) { m.put("stockCurrent", stockCurrent); m.put("stockTotal", stockTotal); m.put("stockResults", new ArrayList<>(stockResults)); }
        return m;
    }

    public final synchronized Map<String, Object> diagnostics() {
        Map<String, Object> m = snapshot();
        m.put("service", "UssdSession");
        return m;
    }

    private void persist(Context app, boolean durable) {
        try {
            UssdStorage.INSTANCE.save(app, snapshot(), durable);
        } catch (Exception ignored) {}
    }
}
