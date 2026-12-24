package expo.modules.mozussd

import android.content.Context
import org.json.JSONObject

/** Compatibility facade for older native call sites. New order logic lives in LacosteOrderExecutor. */
object ClientesMbAgent {
  fun running(c: Context): Boolean = LacosteOrderExecutor.running(c)
  fun hasWork(c: Context): Boolean = LacosteOrderExecutor.hasWork(c)
  fun ownsSession(c: Context, remoteJobId: String?): Boolean = LacosteOrderExecutor.ownsSession(c, remoteJobId)
  fun pause(c: Context) = LacosteOrderExecutor.pause(c)
  fun resume(c: Context) = LacosteOrderExecutor.resume(c)
  fun status(c: Context): Map<String, Any?> = LacosteOrderExecutor.status(c)
  fun history(c: Context): List<Map<String, Any?>> = LacosteOrderExecutor.history(c)
  fun current(c: Context): JSONObject = LacosteOrderExecutor.current(c)
  fun tick(c: Context): Boolean = LacosteOrderExecutor.tick(c)
}
