package expo.modules.mozussd;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public final class UssdTestActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("USSD Test");
        setContentView(tv);
    }
}
