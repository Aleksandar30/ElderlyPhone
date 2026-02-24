package com.elderlyphone.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telephony.TelephonyManager;

/**
 * Listens for phone-state changes and launches the custom incoming-call UI.
 */
public class CallReceiver extends BroadcastReceiver {

    // Track previous state so we fire only on the *transition* to RINGING
    private static String lastState = null;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;

        String state  = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)
                && !TelephonyManager.EXTRA_STATE_RINGING.equals(lastState)) {

            String name  = resolveContactName(context, number);
            String photo = resolveContactPhoto(context, number);
            launchIncomingCallUi(context, number, name, photo);

        } else if (TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
            // Call ended / rejected — tell any open IncomingCallActivity to dismiss
            context.sendBroadcast(new Intent(IncomingCallActivity.ACTION_CALL_ENDED));
        }

        lastState = state;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String resolveContactName(Context ctx, String number) {
        if (number == null || number.isEmpty()) return null;
        Uri uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
        try (Cursor c = ctx.getContentResolver().query(
                uri, new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME},
                null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return null;
    }

    private String resolveContactPhoto(Context ctx, String number) {
        if (number == null || number.isEmpty()) return null;
        Uri uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
        try (Cursor c = ctx.getContentResolver().query(
                uri, new String[]{ContactsContract.PhoneLookup.PHOTO_URI},
                null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return null;
    }

    private void launchIncomingCallUi(Context ctx, String number, String name, String photo) {
        Intent i = new Intent(ctx, IncomingCallActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra("incoming_number", number);
        i.putExtra("caller_name",     name);
        i.putExtra("caller_photo",    photo);
        ctx.startActivity(i);
    }
}
