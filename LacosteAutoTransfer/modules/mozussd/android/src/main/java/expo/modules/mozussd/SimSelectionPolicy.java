package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Automatic SIM choice: active subscriptions only; prefer the SIM with the best recent success/failure score. */
public final class SimSelectionPolicy {
  private SimSelectionPolicy() {}
  public static int chooseSlot(Context context, int requestedSlot) {
    if (context.checkSelfPermission("android.permission.READ_PHONE_STATE") != 0) return -1;
    try {
      SubscriptionManager sm = context.getSystemService(SubscriptionManager.class);
      if (sm == null) return -1;
      List<SubscriptionInfo> active = sm.getActiveSubscriptionInfoList();
      if (active == null || active.isEmpty()) return -1;
      List<Integer> slots = new ArrayList<>();
      for (SubscriptionInfo info : active) if (info.getSimSlotIndex() == 0 || info.getSimSlotIndex() == 1) slots.add(info.getSimSlotIndex());
      if ((requestedSlot == 1 || requestedSlot == 2) && slots.contains(requestedSlot - 1)) return requestedSlot - 1;
      if (requestedSlot == 1 || requestedSlot == 2) return -1;
      if (slots.isEmpty()) return -1;
      SharedPreferences p = UssdStorage.INSTANCE.prefs(context);
      slots.sort(Comparator.comparingDouble(slot -> score(p, slot)));
      int selected = slots.get(slots.size() - 1);
      p.edit().putInt("sim.auto.last", selected).apply();
      return selected;
    } catch (SecurityException e) { return -1; }
  }
  private static double score(SharedPreferences p, int slot) {
    int success = p.getInt("sim." + slot + ".success", 0);
    int failure = p.getInt("sim." + slot + ".failure", 0);
    int last = p.getInt("sim.auto.last", -1);
    // Mildly prefer the other SIM when scores tie, distributing load between active cards.
    return (success * 2.0) - (failure * 3.0) + (last == slot ? -0.25 : 0.25);
  }
  public static void recordOutcome(Context context, int slot, String state, String jobId) {
    if (slot < 0 || slot > 1 || jobId == null || jobId.isEmpty()) return;
    SharedPreferences p = UssdStorage.INSTANCE.prefs(context);
    if (jobId.equals(p.getString("sim.last.outcome.job", ""))) return;
    String key = "sim." + slot + ("COMPLETED".equalsIgnoreCase(state) || "SUCCESS".equalsIgnoreCase(state) ? ".success" : ".failure");
    p.edit().putInt(key, p.getInt(key, 0) + 1).putString("sim.last.outcome.job", jobId).apply();
  }
}
