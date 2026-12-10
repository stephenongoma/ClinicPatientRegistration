package com.afyabora.register;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    private final List<Patient> patientList;
    private final OnPatientClickListener listener;

    public PatientAdapter(List<Patient> patientList, OnPatientClickListener listener) {
        this.patientList = patientList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient patient = patientList.get(position);
        holder.tvPatientTitle.setText(patient.getPatientId() + " - " + patient.getFullName());
        holder.tvPatientDetails.setText(
                patient.getGender() + ", " + patient.getAge() + " yrs | " +
                        patient.getPhone() + " | " + patient.getWard()
        );
        holder.tvAdmissionStatus.setText(
                patient.isAdmitted() ? "Status: Admitted" : "Status: Not Admitted"
        );

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPatientClick(patient);
            }
        });
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView tvPatientTitle, tvPatientDetails, tvAdmissionStatus;

        PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPatientTitle = itemView.findViewById(R.id.tvPatientTitle);
            tvPatientDetails = itemView.findViewById(R.id.tvPatientDetails);
            tvAdmissionStatus = itemView.findViewById(R.id.tvAdmissionStatus);
        }
    }
}