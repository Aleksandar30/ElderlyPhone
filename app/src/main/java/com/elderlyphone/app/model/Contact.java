package com.elderlyphone.app.model;

import android.net.Uri;

public class Contact {
    private String id;
    private String name;
    private String phoneNumber;
    private Uri photoUri;

    public Contact(String id, String name, String phoneNumber, Uri photoUri) {
        this.id = id;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.photoUri = photoUri;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhoneNumber() { return phoneNumber; }
    public Uri getPhotoUri() { return photoUri; }
}
