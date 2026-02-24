package com.elderlyphone.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.elderlyphone.app.adapter.AdminContactAdapter;
import com.elderlyphone.app.model.Contact;
import com.elderlyphone.app.util.PreferencesManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Admin mode: lets the administrator choose which contacts are displayed on the
 * home (user) screen. Reached only via the 4-corner clockwise tap sequence.
 */
public class AdminActivity extends AppCompatActivity {

    private AdminContactAdapter adapter;
    private PreferencesManager preferencesManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        preferencesManager = new PreferencesManager(this);

        RecyclerView list = findViewById(R.id.admin_contacts_list);
        list.setLayoutManager(new LinearLayoutManager(this));

        Set<String> currentSelection = preferencesManager.getSelectedContacts();
        List<Contact> allContacts = loadAllContacts();
        adapter = new AdminContactAdapter(this, allContacts, currentSelection);
        list.setAdapter(adapter);

        Button saveBtn = findViewById(R.id.save_button);
        saveBtn.setOnClickListener(v -> saveAndExit());

        Button backBtn = findViewById(R.id.back_button);
        backBtn.setOnClickListener(v -> saveAndExit());
    }

    private List<Contact> loadAllContacts() {
        List<Contact> contacts = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, getString(R.string.contacts_permission_required),
                    Toast.LENGTH_LONG).show();
            return contacts;
        }

        String[] proj = {
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.PHOTO_URI,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
        };

        try (Cursor c = getContentResolver().query(
                ContactsContract.Contacts.CONTENT_URI, proj,
                ContactsContract.Contacts.HAS_PHONE_NUMBER + " = 1", null,
                ContactsContract.Contacts.DISPLAY_NAME + " ASC")) {

            if (c != null) {
                while (c.moveToNext()) {
                    String id = c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts._ID));
                    String name = c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME));
                    String photoStr = c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_URI));
                    Uri photoUri = photoStr != null ? Uri.parse(photoStr) : null;
                    String phone = queryPhone(id);
                    if (phone != null) contacts.add(new Contact(id, name, phone, photoUri));
                }
            }
        } catch (Exception ignored) {}

        return contacts;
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

    private void saveAndExit() {
        if (adapter != null) {
            preferencesManager.saveSelectedContacts(adapter.getSelectedContactIds());
        }
        finish();   // Returns to MainActivity, which re-engages lock task in onResume
    }

    @Override
    public void onBackPressed() {
        saveAndExit();
    }
}
