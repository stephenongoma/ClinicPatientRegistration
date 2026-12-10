package com.afyabora.register;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String COLLECTION_PATIENTS = "patients";

    private EditText etPatientId, etFullName, etAge, etPhone;
    private RadioGroup rgGender;
    private RadioButton rbFemale, rbMale;
    private Spinner spWard;
    private SwitchMaterial swAdmitted;
    private Button btnCreate, btnSearch, btnUpdate, btnDelete, btnClear;

    private FirebaseFirestore db;
    private ListenerRegistration patientsListener;
    private final List<Patient> patientList = new ArrayList<>();
    private PatientAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();

        initViews();
        setupRecyclerView();
        setupListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        listenToPatientsRealtime();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (patientsListener != null) {
            patientsListener.remove();
        }
    }

    private void initViews() {
        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        rgGender = findViewById(R.id.rgGender);
        rbFemale = findViewById(R.id.rbFemale);
        rbMale = findViewById(R.id.rbMale);
        spWard = findViewById(R.id.spWard);
        swAdmitted = findViewById(R.id.swAdmitted);

        btnCreate = findViewById(R.id.btnCreate);
        btnSearch = findViewById(R.id.btnSearch);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        btnClear = findViewById(R.id.btnClear);
    }

    private void setupRecyclerView() {
        RecyclerView rvPatients = findViewById(R.id.rvPatients);
        rvPatients.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PatientAdapter(patientList, this::populateForm);
        rvPatients.setAdapter(adapter);
    }

    private void setupListeners() {
        btnCreate.setOnClickListener(v -> createPatient());
        btnSearch.setOnClickListener(v -> searchPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> confirmDeletePatient());
        btnClear.setOnClickListener(v -> clearForm());
    }

    // --- Validation ---
    private boolean validatePatientId() {
        String id = etPatientId.getText().toString().trim();
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("ID must be P followed by 4 digits (e.g. P0001)");
            etPatientId.requestFocus();
            return false;
        }
        return true;
    }

    private boolean validateAllFields(boolean requireId) {
        if (requireId && !validatePatientId()) {
            return false;
        }

        String name = etFullName.getText().toString().trim();
        if (TextUtils.isEmpty(name) || name.length() < 3) {
            etFullName.setError("Full name must be at least 3 characters");
            etFullName.requestFocus();
            return false;
        }

        if (rgGender.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Please select Female or Male", Toast.LENGTH_SHORT).show();
            return false;
        }

        String ageStr = etAge.getText().toString().trim();
        if (TextUtils.isEmpty(ageStr)) {
            etAge.setError("Age is required");
            etAge.requestFocus();
            return false;
        }
        int age = Integer.parseInt(ageStr);
        if (age < 0 || age > 120) {
            etAge.setError("Age must be between 0 and 120");
            etAge.requestFocus();
            return false;
        }

        String phone = etPhone.getText().toString().trim();
        if (!phone.matches("^(07|01)\\d{8}$")) {
            etPhone.setError("Phone must be 10 digits starting with 07 or 01");
            etPhone.requestFocus();
            return false;
        }

        return true;
    }

    private String getSelectedGender() {
        int checkedId = rgGender.getCheckedRadioButtonId();
        if (checkedId == R.id.rbFemale) return "Female";
        if (checkedId == R.id.rbMale) return "Male";
        return "";
    }

    // --- 3. CREATE (Do not overwrite existing patientId) ---
    private void createPatient() {
        if (!validateAllFields(true)) return;

        String patientId = etPatientId.getText().toString().trim();
        DocumentReference docRef = db.collection(COLLECTION_PATIENTS).document(patientId);

        docRef.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                etPatientId.setError("Patient ID already exists");
                etPatientId.requestFocus();
                Toast.makeText(this, "Duplicate ID: " + patientId + " already exists", Toast.LENGTH_SHORT).show();
            } else {
                Patient patient = buildPatientFromForm(patientId);
                docRef.set(patient)
                        .addOnSuccessListener(unused -> {
                            Toast.makeText(this, "Patient registered", Toast.LENGTH_SHORT).show();
                            clearForm();
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Error saving: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Check failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // --- 4a. READ BY ID & FILL FORM ---
    private void searchPatient() {
        if (!validatePatientId()) return;

        String patientId = etPatientId.getText().toString().trim();
        db.collection(COLLECTION_PATIENTS).document(patientId).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        Patient patient = snapshot.toObject(Patient.class);
                        if (patient != null) {
                            if (TextUtils.isEmpty(patient.getPatientId())) {
                                patient.setPatientId(snapshot.getId());
                            }
                            populateForm(patient);
                            Toast.makeText(this, "Patient loaded", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "No patient found with ID " + patientId, Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Search error: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // --- 4b. REAL-TIME LIST IN RECYCLERVIEW ---
    private void listenToPatientsRealtime() {
        patientsListener = db.collection(COLLECTION_PATIENTS)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Listen failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (snapshots != null) {
                        patientList.clear();
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            Patient p = doc.toObject(Patient.class);
                            if (p != null) {
                                if (TextUtils.isEmpty(p.getPatientId())) {
                                    p.setPatientId(doc.getId());
                                }
                                patientList.add(p);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    // --- 5. UPDATE (Phone, Ward, Admitted) ---
    private void updatePatient() {
        if (!validateAllFields(true)) return;

        String patientId = etPatientId.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        Map<String, Object> updates = new HashMap<>();
        updates.put("phone", phone);
        updates.put("ward", ward);
        updates.put("admitted", admitted);

        db.collection(COLLECTION_PATIENTS).document(patientId)
                .update(updates)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Patient updated", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Update failed (does ID exist?): " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // --- 6. DELETE WITH CONFIRMATION DIALOG ---
    private void confirmDeletePatient() {
        if (!validatePatientId()) return;

        String patientId = etPatientId.getText().toString().trim();
        new AlertDialog.Builder(this)
                .setTitle("Delete Patient")
                .setMessage("Are you sure you want to delete patient " + patientId + "?")
                .setPositiveButton("Delete", (dialog, which) ->
                        db.collection(COLLECTION_PATIENTS).document(patientId)
                                .delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Patient deleted", Toast.LENGTH_SHORT).show();
                                    clearForm();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Delete error: " + e.getMessage(), Toast.LENGTH_LONG).show()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private Patient buildPatientFromForm(String patientId) {
        String name = etFullName.getText().toString().trim();
        String gender = getSelectedGender();
        int age = Integer.parseInt(etAge.getText().toString().trim());
        String phone = etPhone.getText().toString().trim();
        String ward = spWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();
        return new Patient(patientId, name, gender, age, phone, ward, admitted);
    }

    private void populateForm(Patient patient) {
        etPatientId.setText(patient.getPatientId());
        etFullName.setText(patient.getFullName());

        if ("Female".equalsIgnoreCase(patient.getGender())) {
            rbFemale.setChecked(true);
        } else if ("Male".equalsIgnoreCase(patient.getGender())) {
            rbMale.setChecked(true);
        }

        etAge.setText(String.valueOf(patient.getAge()));
        etPhone.setText(patient.getPhone());

        ArrayAdapter<CharSequence> wardAdapter = (ArrayAdapter<CharSequence>) spWard.getAdapter();
        if (wardAdapter != null) {
            int pos = wardAdapter.getPosition(patient.getWard());
            if (pos >= 0) spWard.setSelection(pos);
        }

        swAdmitted.setChecked(patient.isAdmitted());
    }

    private void clearForm() {
        etPatientId.setText("");
        etFullName.setText("");
        rgGender.clearCheck();
        etAge.setText("");
        etPhone.setText("");
        spWard.setSelection(0);
        swAdmitted.setChecked(false);
        etPatientId.setError(null);
        etFullName.setError(null);
        etAge.setError(null);
        etPhone.setError(null);
    }
}