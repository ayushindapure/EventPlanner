package com.example.eventplanner.ui.addevent;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.example.eventplanner.R;
import com.example.eventplanner.model.Event;
import com.example.eventplanner.ui.EventViewModel;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class AddEventFragment extends Fragment {

    private EventViewModel eventViewModel;

    private TextInputEditText editTitle, editLocation;
    private TextInputLayout layoutTitle, layoutDate;
    private AutoCompleteTextView spinnerCategory;
    private Button btnPickDate, btnSave, btnDelete;

    private Calendar selectedCalendar = null;
    private Event existingEvent = null; // non-null means edit mode

    private static final SimpleDateFormat DISPLAY_FORMAT =
            new SimpleDateFormat("EEE, dd MMM yyyy  HH:mm", Locale.getDefault());

    private static final String[] CATEGORIES = {"Work", "Social", "Travel", "Health", "Education", "Other"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_event, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        eventViewModel = new ViewModelProvider(requireActivity()).get(EventViewModel.class);

        editTitle = view.findViewById(R.id.edit_title);
        editLocation = view.findViewById(R.id.edit_location);
        layoutTitle = view.findViewById(R.id.layout_title);
        layoutDate = view.findViewById(R.id.layout_date);
        spinnerCategory = view.findViewById(R.id.spinner_category);
        btnPickDate = view.findViewById(R.id.btn_pick_date);
        btnSave = view.findViewById(R.id.btn_save);
        btnDelete = view.findViewById(R.id.btn_delete);

        // Set up category dropdown
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, CATEGORIES);
        spinnerCategory.setAdapter(categoryAdapter);
        spinnerCategory.setText(CATEGORIES[0], false);

        btnPickDate.setOnClickListener(v -> showDateTimePicker(view));

        btnSave.setOnClickListener(v -> saveEvent(view));

        // Check if edit mode
        int eventId = getArguments() != null ? getArguments().getInt("eventId", -1) : -1;
        if (eventId != -1) {
            btnDelete.setVisibility(View.VISIBLE);
            eventViewModel.getEventById(eventId).observe(getViewLifecycleOwner(), event -> {
                if (event != null && existingEvent == null) {
                    existingEvent = event;
                    populateFields(event);
                }
            });
            btnDelete.setOnClickListener(v -> {
                if (existingEvent != null) {
                    eventViewModel.delete(existingEvent);
                    Snackbar.make(view, "Event deleted", Snackbar.LENGTH_SHORT).show();
                    Navigation.findNavController(view).navigateUp();
                }
            });
        } else {
            btnDelete.setVisibility(View.GONE);
        }
    }

    private void populateFields(Event event) {
        editTitle.setText(event.getTitle());
        editLocation.setText(event.getLocation());
        spinnerCategory.setText(event.getCategory(), false);

        selectedCalendar = Calendar.getInstance();
        selectedCalendar.setTimeInMillis(event.getDateTimeMillis());
        btnPickDate.setText(DISPLAY_FORMAT.format(selectedCalendar.getTime()));
    }

    private void showDateTimePicker(View view) {
        final Calendar now = Calendar.getInstance();
        DatePickerDialog datePicker = new DatePickerDialog(
                requireContext(),
                (dp, year, month, day) -> {
                    TimePickerDialog timePicker = new TimePickerDialog(
                            requireContext(),
                            (tp, hour, minute) -> {
                                Calendar picked = Calendar.getInstance();
                                picked.set(year, month, day, hour, minute, 0);
                                picked.set(Calendar.MILLISECOND, 0);

                                // Validation: no past dates for new events
                                if (existingEvent == null && picked.before(now)) {
                                    Snackbar.make(view, "Cannot pick a date in the past", Snackbar.LENGTH_LONG).show();
                                    return;
                                }
                                selectedCalendar = picked;
                                btnPickDate.setText(DISPLAY_FORMAT.format(picked.getTime()));
                                layoutDate.setError(null);
                            },
                            now.get(Calendar.HOUR_OF_DAY),
                            now.get(Calendar.MINUTE),
                            true
                    );
                    timePicker.show();
                },
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH)
        );
        // Restrict past dates at DatePicker level for new events
        if (existingEvent == null) {
            datePicker.getDatePicker().setMinDate(now.getTimeInMillis());
        }
        datePicker.show();
    }

    private void saveEvent(View view) {
        boolean valid = true;

        String title = editTitle.getText() != null ? editTitle.getText().toString().trim() : "";
        String location = editLocation.getText() != null ? editLocation.getText().toString().trim() : "";
        String category = spinnerCategory.getText().toString().trim();
        if (category.isEmpty()) category = CATEGORIES[0];

        // Title validation
        if (title.isEmpty()) {
            layoutTitle.setError("Title is required");
            valid = false;
        } else {
            layoutTitle.setError(null);
        }

        // Date validation
        if (selectedCalendar == null) {
            layoutDate.setError("Please pick a date and time");
            valid = false;
        } else {
            layoutDate.setError(null);
        }

        if (!valid) {
            Snackbar.make(view, "Please fix the errors above", Snackbar.LENGTH_LONG).show();
            return;
        }

        if (existingEvent == null) {
            // Create new
            Event event = new Event(title, category, location, selectedCalendar.getTimeInMillis());
            eventViewModel.insert(event);
            Snackbar.make(view, "Event added!", Snackbar.LENGTH_SHORT).show();
        } else {
            // Update existing
            existingEvent.setTitle(title);
            existingEvent.setCategory(category);
            existingEvent.setLocation(location);
            existingEvent.setDateTimeMillis(selectedCalendar.getTimeInMillis());
            eventViewModel.update(existingEvent);
            Snackbar.make(view, "Event updated!", Snackbar.LENGTH_SHORT).show();
        }

        Navigation.findNavController(view).navigateUp();
    }
}
