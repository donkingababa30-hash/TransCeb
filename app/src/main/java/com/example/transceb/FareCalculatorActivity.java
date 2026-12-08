package com.example.transceb;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class FareCalculatorActivity extends AppCompatActivity {

    private RadioGroup rgVehicleType;
    private RadioButton rbModernJeep;
    private RadioButton rbTaxi;
    private RadioButton rbHabalHabal;
    private RadioButton rbMyBus;

    private RadioGroup rgPassengerCategory;
    private RadioButton rbDiscounted;

    private EditText txtDistanceKm;
    private TextView lblTotalFare;
    private TextView lblFareSummaryTag;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fare_calculator);

        ImageButton btnBackToolbar = findViewById(R.id.btnBackToolbar);
        ImageButton btnHomeToolbar = findViewById(R.id.btnHomeToolbar);
        ImageButton btnFareInfo = findViewById(R.id.btnFareInfo);

        rgVehicleType = findViewById(R.id.rgVehicleType);
        rbModernJeep = findViewById(R.id.rbModernJeep);
        rbTaxi = findViewById(R.id.rbTaxi);
        rbHabalHabal = findViewById(R.id.rbHabalHabal);
        rbMyBus = findViewById(R.id.rbMyBus);

        rgPassengerCategory = findViewById(R.id.rgPassengerCategory);
        rbDiscounted = findViewById(R.id.rbDiscounted);

        txtDistanceKm = findViewById(R.id.txtDistanceKm);
        lblTotalFare = findViewById(R.id.lblTotalFare);
        lblFareSummaryTag = findViewById(R.id.lblFareSummaryTag);

        Button btnCalculateFare = findViewById(R.id.btnCalculateFare);

        TextView presetItParkColon = findViewById(R.id.presetItParkColon);
        TextView presetAyalaSm = findViewById(R.id.presetAyalaSm);
        TextView presetAirportFuente = findViewById(R.id.presetAirportFuente);
        TextView presetTalambanColon = findViewById(R.id.presetTalambanColon);

        if (btnBackToolbar != null) {
            btnBackToolbar.setOnClickListener(v -> finish());
        }

        if (btnHomeToolbar != null) {
            btnHomeToolbar.setOnClickListener(v -> goHome());
        }

        if (btnFareInfo != null) {
            btnFareInfo.setOnClickListener(v -> showFareInfoDialog());
        }

        if (presetItParkColon != null) {
            presetItParkColon.setOnClickListener(v -> setDistanceValue("6.5"));
        }
        if (presetAyalaSm != null) {
            presetAyalaSm.setOnClickListener(v -> setDistanceValue("3.2"));
        }
        if (presetAirportFuente != null) {
            presetAirportFuente.setOnClickListener(v -> setDistanceValue("14.0"));
        }
        if (presetTalambanColon != null) {
            presetTalambanColon.setOnClickListener(v -> setDistanceValue("10.5"));
        }

        if (rgVehicleType != null) {
            rgVehicleType.setOnCheckedChangeListener((group, checkedId) -> calculateFare());
        }

        if (rgPassengerCategory != null) {
            rgPassengerCategory.setOnCheckedChangeListener((group, checkedId) -> calculateFare());
        }

        if (txtDistanceKm != null) {
            txtDistanceKm.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    calculateFare();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        if (btnCalculateFare != null) {
            btnCalculateFare.setOnClickListener(v -> {
                calculateFare();
                Toast.makeText(this, "Fare updated based on official Cebu transit rates", Toast.LENGTH_SHORT).show();
            });
        }

        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("distance_km")) {
            double passedDist = intent.getDoubleExtra("distance_km", 0.0);
            if (passedDist > 0 && txtDistanceKm != null) {
                String distStr = String.format(Locale.US, "%.1f", passedDist);
                txtDistanceKm.setText(distStr);
                txtDistanceKm.setSelection(distStr.length());
            }
        }

        calculateFare();
    }

    private void goHome() {
        Intent intent = new Intent(FareCalculatorActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void setDistanceValue(String distStr) {
        if (txtDistanceKm != null) {
            txtDistanceKm.setText(distStr);
            txtDistanceKm.setSelection(distStr.length());
            calculateFare();
        }
    }

    private void showFareInfoDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Official Cebu Fare Rates (Effective Sept 28, 2026)")
                .setMessage("• Traditional Jeepney: ₱14.00 base (first 4 km) + ₱2.00/km succeeding\n\n" +
                        "• Modern Jeepney (M-PUJ): ₱17.00 base (first 4 km) + ₱2.40/km succeeding\n\n" +
                        "• Taxi: ₱45.00 flagdown + ₱13.50/km\n\n" +
                        "• Habal-Habal: ₱25.00 base (first 2 km) + ₱10.00/km\n\n" +
                        "• MyBus Express: ₱25.00 flat fare\n\n" +
                        "• Discount: 20% mandatory discount for Students, Senior Citizens, and PWDs.")
                .setPositiveButton("Understood", null)
                .show();
    }

    private void calculateFare() {
        if (txtDistanceKm == null || lblTotalFare == null || lblFareSummaryTag == null) return;

        String distInput = txtDistanceKm.getText().toString().trim();
        double distanceKm = 0.0;
        if (!distInput.isEmpty()) {
            try {
                distanceKm = Double.parseDouble(distInput);
            } catch (NumberFormatException ignored) {}
        }

        boolean isDiscounted = rbDiscounted != null && rbDiscounted.isChecked();

        double baseFare;
        double baseDistanceLimit;
        double perKmRate;
        String vehicleName;

        if (rbModernJeep != null && rbModernJeep.isChecked()) {
            vehicleName = "Modern Jeepney";
            baseFare = 17.00;
            baseDistanceLimit = 4.0;
            perKmRate = 2.40;
        } else if (rbTaxi != null && rbTaxi.isChecked()) {
            vehicleName = "Taxi";
            baseFare = 45.00;
            baseDistanceLimit = 0.0;
            perKmRate = 13.50;
        } else if (rbHabalHabal != null && rbHabalHabal.isChecked()) {
            vehicleName = "Habal-Habal";
            baseFare = 25.00;
            baseDistanceLimit = 2.0;
            perKmRate = 10.00;
        } else if (rbMyBus != null && rbMyBus.isChecked()) {
            vehicleName = "MyBus Express";
            baseFare = 25.00;
            baseDistanceLimit = 999.0;
            perKmRate = 0.0;
        } else {
            vehicleName = "Traditional Jeepney";
            baseFare = 14.00;
            baseDistanceLimit = 4.0;
            perKmRate = 2.00;
        }

        double extraKm = Math.max(0.0, distanceKm - baseDistanceLimit);
        double subtotal = baseFare + (extraKm * perKmRate);

        double totalFare = isDiscounted ? subtotal * 0.80 : subtotal;
        totalFare = Math.max(0.0, totalFare);

        lblTotalFare.setText(String.format(Locale.US, "₱%.2f", totalFare));

        String categoryText = isDiscounted ? "20% Discount Applied" : "Regular Fare";
        lblFareSummaryTag.setText(String.format(Locale.US, "%s • %.1f km • %s", vehicleName, distanceKm, categoryText));
    }
}
