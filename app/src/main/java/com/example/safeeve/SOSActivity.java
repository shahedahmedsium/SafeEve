package com.example.safeeve;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class SOSActivity extends AppCompatActivity {

    private EditText etName, etNumber;
    private Button btnAdd;
    private RecyclerView rvContacts;
    private ContactsAdapter adapter;
    private List<EmergencyContact> contactList;

    private static final String PREFS_NAME = "sos_contacts";
    private static final String KEY_CONTACTS_LIST = "contacts_list";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);

        etName = findViewById(R.id.et_contact_name);
        etNumber = findViewById(R.id.et_contact_number);
        btnAdd = findViewById(R.id.btn_add_contact);
        rvContacts = findViewById(R.id.rv_contacts);

        contactList = new ArrayList<>();
        adapter = new ContactsAdapter(contactList, position -> {
            contactList.remove(position);
            saveContacts();
            adapter.notifyItemRemoved(position);
            Toast.makeText(this, "Contact removed.", Toast.LENGTH_SHORT).show();
        });

        rvContacts.setLayoutManager(new LinearLayoutManager(this));
        rvContacts.setAdapter(adapter);

        loadContacts();

        btnAdd.setOnClickListener(v -> addContact());
    }

    private void loadContacts() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_CONTACTS_LIST, null);
        if (json != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<EmergencyContact>>() {}.getType();
            contactList.clear();
            contactList.addAll(gson.fromJson(json, type));
            adapter.notifyDataSetChanged();
        }
    }

    private void saveContacts() {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        Gson gson = new Gson();
        String json = gson.toJson(contactList);
        editor.putString(KEY_CONTACTS_LIST, json);
        editor.apply();
    }

    private void addContact() {
        String name = etName.getText().toString().trim();
        String number = etNumber.getText().toString().trim();

        if (TextUtils.isEmpty(number)) {
            Toast.makeText(this, "Phone number is required!", Toast.LENGTH_SHORT).show();
            return;
        }

        contactList.add(new EmergencyContact(name, number));
        saveContacts();
        adapter.notifyItemInserted(contactList.size() - 1);

        etName.setText("");
        etNumber.setText("");
        Toast.makeText(this, "Contact added successfully!", Toast.LENGTH_SHORT).show();
    }
}