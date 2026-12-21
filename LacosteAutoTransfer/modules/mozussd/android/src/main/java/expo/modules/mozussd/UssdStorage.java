package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

public final class UssdStorage {
  public static final UssdStorage INSTANCE = new UssdStorage();
  private UssdStorage() {}
  public SharedPreferences prefs(Context c) { return c.getApplicationContext().getSharedPreferences("mozusd.native.v2", 0); }
  public Map<String,Object> toMap(JSONObject json) {
    Map<String,Object> out = new LinkedHashMap<>(); Iterator<String> it=json.keys();
    while(it.hasNext()){ String k=it.next(); out.put(k, convert(json.opt(k))); } return out;
  }
  private Object convert(Object v) {
    if(v==null || v==JSONObject.NULL) return null;
    if(v instanceof JSONObject) return toMap((JSONObject)v);
    if(v instanceof JSONArray){ JSONArray a=(JSONArray)v; List<Object> l=new ArrayList<>(); for(int i=0;i<a.length();i++) l.add(convert(a.opt(i))); return l; }
    return v;
  }
  public synchronized void save(Context c, Map<String,? extends Object> result, boolean terminal) {
    SharedPreferences p=prefs(c); SharedPreferences.Editor e=p.edit().putString("session",new JSONObject(result).toString());
    if(terminal){ JSONArray old=new JSONArray(p.getString("history","[]")); JSONArray n=new JSONArray().put(new JSONObject(result));
      for(int i=0;i<Math.min(old.length(),199);i++){ JSONObject item=old.optJSONObject(i); if(item==null || !Objects.equals(item.optString("sessionId"),String.valueOf(result.get("sessionId")))) n.put(old.opt(i)); } e.putString("history",n.toString()); }
    e.commit();
  }
  public List<Map<String,Object>> history(Context c){ JSONArray a=new JSONArray(prefs(c).getString("history","[]")); List<Map<String,Object>> out=new ArrayList<>(); for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)out.add(toMap(o));}return out; }
}
