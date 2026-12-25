package expo.modules.mozussd

import android.content.Context
import org.json.JSONObject

/**
 * Compatibilidade com chamadas antigas.
 * LacosteOrderExecutor é implementado em Java e expõe os métodos através de INSTANCE.
 */
object ClientesMbAgent {
  fun running(c: Context): Boolean = LacosteOrderExecutor.INSTANCE.running(c)
  fun hasWork(c: Context): Boolean = LacosteOrderExecutor.INSTANCE.hasWork(c)
  fun ownsSession(c: Context, remoteJobId: String?): Boolean =
    LacosteOrderExecutor.INSTANCE.ownsSession(c, remoteJobId)
  fun pause(c: Context) = LacosteOrderExecutor.INSTANCE.pause(c)
  fun resume(c: Context) = LacosteOrderExecutor.INSTANCE.resume(c)
  fun status(c: Context): Map<String, Any?> = LacosteOrderExecutor.INSTANCE.status(c)
  fun history(c: Context): List<Map<String, Any?>> = LacosteOrderExecutor.INSTANCE.history(c)
  fun current(c: Context): JSONObject = LacosteOrderExecutor.INSTANCE.current(c)
  fun tick(c: Context): Boolean = LacosteOrderExecutor.INSTANCE.tick(c)
}
