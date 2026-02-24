package com.elderlyphone.app;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.telecom.TelecomManager;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

/**
 * Full-screen activity shown when a call arrives.
 * Finishes itself automatically when the call ends (via CALL_ENDED broadcast from CallReceiver).
 */
public class IncomingCallActivity extends AppCompatActivity {

    static final String ACTION_CALL_ENDED = "com.elderlyphone.app.CALL_ENDED";

    private final BroadcastReceiver callEndedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Show above lock screen and wake device
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (km != null) km.requestDismissKeyguard(this, null);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            );
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_incoming_call);

        String number = getIntent().getStringExtra("incoming_number");
        String name   = getIntent().getStringExtra("caller_name");
        String photoStr = getIntent().getStringExtra("caller_photo");

        TextView callerNameView = findViewById(R.id.caller_name);
        TextView callerNumberView = findViewById(R.id.caller_number);
        ImageView callerPhotoView = findViewById(R.id.caller_photo);

        callerNameView.setText(name != null && !name.isEmpty() ? name : getString(R.string.unknown_caller));
        callerNumberView.setText(number != null ? number : "");

        if (photoStr != null) {
            Glide.with(this)
                    .load(Uri.parse(photoStr))
                    .placeholder(R.drawable.ic_person_placeholder)
                    .error(R.drawable.ic_person_placeholder)
                    .circleCrop()
                    .into(callerPhotoView);
        } else {
            callerPhotoView.setImageResource(R.drawable.ic_person_placeholder);
        }

        findViewById(R.id.answer_button).setOnClickListener(v -> answerCall());
        findViewById(R.id.decline_button).setOnClickListener(v -> declineCall());
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(callEndedReceiver, new IntentFilter(ACTION_CALL_ENDED));
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { unregisterReceiver(callEndedReceiver); } catch (Exception ignored) {}
    }

    private void answerCall() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            TelecomManager tm = (TelecomManager) getSystemService(TELECOM_SERVICE);
            if (tm != null) {
                try { tm.acceptRingingCall(); } catch (Exception ignored) {}
            }
        }
        finish();
    }

    private void declineCall() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            TelecomManager tm = (TelecomManager) getSystemService(TELECOM_SERVICE);
            if (tm != null) {
                try { tm.endCall(); } catch (Exception ignored) {}
            }
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        // Cannot dismiss incoming call with back button
    }
}
