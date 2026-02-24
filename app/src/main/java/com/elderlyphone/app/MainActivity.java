package com.elderlyphone.app;

import android.Manifest;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.elderlyphone.app.adapter.ContactGridAdapter;
import com.elderlyphone.app.model.Contact;
import com.elderlyphone.app.util.PreferencesManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1001;

    // Corner tap zone: 18% of screen dimension (large enough for elderly fingers)
    private static final float CORNER_FRACTION = 0.18f;

    // 5 seconds to complete the 4-corner sequence
    private static final long CORNER_TIMEOUT_MS = 5000;

    private RecyclerView contactsGrid;
    private ContactGridAdapter adapter;
    private View emptyState;
    private PreferencesManager preferencesManager;

    // Corner sequence state: 0=idle, 1=TL done, 2=TR done, 3=BR done
    private int cornerStep = 0;
    private long cornerSequenceStart = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Keep screen on; go full-screen
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_main);

        preferencesManager = new PreferencesManager(this);

        emptyState = findViewById(R.id.empty_state);
        contactsGrid = findViewById(R.id.contacts_grid);
        contactsGrid.setLayoutManager(new GridLayoutManager(this, 2));

        adapter = new ContactGridAdapter(this, new ArrayList<>(), this::onContactClicked);
        contactsGrid.setAdapter(adapter);

        requestNeededPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadContacts();
        engageLockTask();
    }

    // ── Lock task (screen pinning) ────────────────────────────────────────────

    private void engageLockTask() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (am.getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE) return;
        }
        try {
            startLockTask();
        } catch (Exception ignored) {
            // Requires device owner or user-initiated pin. The user will be prompted
            // by the system the first time; after that it remains pinned until the
            // corner sequence is used.
        }
    }

    // ── Contacts ──────────────────────────────────────────────────────────────

    private void loadContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) return;

        Set<String> selectedIds = preferencesManager.getSelectedContacts();
        List<Contact> contacts = new ArrayList<>();

        for (String id : selectedIds) {
            Contact c = queryContactById(id);
            if (c != null) contacts.add(c);
        }

        adapter.setContacts(contacts);
        emptyState.setVisibility(contacts.isEmpty() ? View.VISIBLE : View.GONE);
        contactsGrid.setVisibility(contacts.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private Contact queryContactById(String contactId) {
        String[] proj = {
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.PHOTO_URI
        };
        try (Cursor c = getContentResolver().query(
                ContactsContract.Contacts.CONTENT_URI, proj,
                ContactsContract.Contacts._ID + " = ?",
                new String[]{contactId}, null)) {

            if (c != null && c.moveToFirst()) {
                String id = c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts._ID));
                String name = c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME));
                String photoStr = c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_URI));
                Uri photoUri = photoStr != null ? Uri.parse(photoStr) : null;
                String phone = queryPhone(id);
                return new Contact(id, name, phone, photoUri);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String queryPhone(String contactId) {
        try (Cursor c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                new String[]{contactId}, null)) {

            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return null;
    }

    // ── Call ──────────────────────────────────────────────────────────────────

    private void onContactClicked(Contact contact) {
        if (contact.getPhoneNumber() == null) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) return;

        Intent intent = new Intent(Intent.ACTION_CALL);
        intent.setData(Uri.parse("tel:" + contact.getPhoneNumber()));
        startActivity(intent);
    }

    // ── Corner-sequence detection ─────────────────────────────────────────────
    //
    // Clockwise from top-left: TL → TR → BR → BL
    //
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            checkCorner(event.getRawX(), event.getRawY());
        }
        return super.dispatchTouchEvent(event);
    }

    private void checkCorner(float x, float y) {
        int w = getWindow().getDecorView().getWidth();
        int h = getWindow().getDecorView().getHeight();
        float cx = w * CORNER_FRACTION;
        float cy = h * CORNER_FRACTION;

        boolean tl = x < cx && y < cy;
        boolean tr = x > w - cx && y < cy;
        boolean br = x > w - cx && y > h - cy;
        boolean bl = x < cx && y > h - cy;

        // Reset if timed out
        if (cornerStep > 0 &&
                System.currentTimeMillis() - cornerSequenceStart > CORNER_TIMEOUT_MS) {
            cornerStep = 0;
        }

        switch (cornerStep) {
            case 0:
                if (tl) { cornerStep = 1; cornerSequenceStart = System.currentTimeMillis(); }
                break;
            case 1:
                if (tr)  { cornerStep = 2; }
                else if (!tl) { cornerStep = 0; }   // wrong corner resets
                break;
            case 2:
                if (br)  { cornerStep = 3; }
                else     { cornerStep = 0; }
                break;
            case 3:
                if (bl)  { cornerStep = 0; openAdminMode(); }
                else     { cornerStep = 0; }
                break;
        }
    }

    private void openAdminMode() {
        try { stopLockTask(); } catch (Exception ignored) {}
        startActivity(new Intent(this, AdminActivity.class));
    }

    // ── System nav overrides ──────────────────────────────────────────────────

    @Override
    public void onBackPressed() {
        // Intentionally swallowed — user cannot exit
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    private void requestNeededPermissions() {
        List<String> needed = new ArrayList<>();
        String[] perms = {
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CALL_LOG,
        };
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // ANSWER_PHONE_CALLS requires API 26
        }
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED)
                needed.add(p);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS)
                        != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ANSWER_PHONE_CALLS);
        }
        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    needed.toArray(new String[0]), PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, @NonNull String[] perms,
                                            @NonNull int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == PERMISSION_REQUEST_CODE) loadContacts();
    }
}
