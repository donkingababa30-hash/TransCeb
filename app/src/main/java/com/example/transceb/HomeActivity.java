package com.example.transceb;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class HomeActivity extends AppCompatActivity {

    private EditText txtSearchJeepney;

    private TextView chip04L;
    private TextView chip13C;
    private TextView chip17B;
    private TextView chip62B;

    private View cardFareCalculator;
    private View cardAttractionExplorer;
    private View cardMapGuide;
    private View cardTerminals;

    private View cardRoute04L;
    private View cardRoute13C;
    private View cardRoute17B;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        TextView lblWelcomeUser = findViewById(R.id.lblWelcomeUser);
        TextView lblUsernameTag = findViewById(R.id.lblUsernameTag);
        txtSearchJeepney = findViewById(R.id.txtSearchJeepney);

        chip04L = findViewById(R.id.chip04L);
        chip13C = findViewById(R.id.chip13C);
        chip17B = findViewById(R.id.chip17B);
        chip62B = findViewById(R.id.chip62B);

        cardFareCalculator = findViewById(R.id.cardFareCalculator);
        cardAttractionExplorer = findViewById(R.id.cardAttractionExplorer);
        cardMapGuide = findViewById(R.id.cardMapGuide);
        cardTerminals = findViewById(R.id.cardTerminals);

        cardRoute04L = findViewById(R.id.cardRoute04L);
        cardRoute13C = findViewById(R.id.cardRoute13C);
        cardRoute17B = findViewById(R.id.cardRoute17B);

        ImageButton btnLogoutHome = findViewById(R.id.btnLogoutHome);

        Intent intent = getIntent();
        String passedUser = intent != null ? intent.getStringExtra("username") : null;
        String username = (passedUser != null && !passedUser.isEmpty()) ? passedUser : "Commuter";

        View btnMapViewer = findViewById(R.id.btnMapViewer);
        if (btnMapViewer != null) {
            btnMapViewer.setOnClickListener(v -> {
                Intent intentMap = new Intent(HomeActivity.this, MapViewerActivity.class);
                intentMap.putExtra("username", username);
                startActivity(intentMap);
            });
        }

        if (btnLogoutHome != null) {
            btnLogoutHome.setOnClickListener(v -> {
                Toast.makeText(HomeActivity.this, "Signed out successfully", Toast.LENGTH_SHORT).show();
                Intent loginIntent = new Intent(HomeActivity.this, LoginActivity.class);
                loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(loginIntent);
                finish();
            });
        }

        if (lblWelcomeUser != null) {
            lblWelcomeUser.setText(getString(R.string.welcome_commuter, username));
        }
        if (lblUsernameTag != null) {
            lblUsernameTag.setText("Metro Cebu Transit Guide");
        }

        if (txtSearchJeepney != null) {
            txtSearchJeepney.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterRoutes(s.toString().trim());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        setupChipListeners();
        setupServiceListeners();
        setupRouteCardListeners();
    }

    private void setupChipListeners() {
        if (chip04L != null) {
            chip04L.setOnClickListener(v -> setChipSearchText("04L"));
        }
        if (chip13C != null) {
            chip13C.setOnClickListener(v -> setChipSearchText("13C"));
        }
        if (chip17B != null) {
            chip17B.setOnClickListener(v -> setChipSearchText("17B"));
        }
        if (chip62B != null) {
            chip62B.setOnClickListener(v -> setChipSearchText("62B"));
        }
    }

    private void setChipSearchText(String text) {
        if (txtSearchJeepney != null) {
            txtSearchJeepney.setText(text);
            txtSearchJeepney.setSelection(text.length());
        }
    }

    private void setupServiceListeners() {
        if (cardFareCalculator != null) {
            cardFareCalculator.setOnClickListener(v -> {
                Intent intentFare = new Intent(HomeActivity.this, FareCalculatorActivity.class);
                startActivity(intentFare);
            });
        }

        if (cardAttractionExplorer != null) {
            cardAttractionExplorer.setOnClickListener(v -> openAttractionExplorer());
        }

        if (cardMapGuide != null) {
            cardMapGuide.setOnClickListener(v -> {
                Intent intentMap = new Intent(HomeActivity.this, MapViewerActivity.class);
                Intent currentIntent = getIntent();
                String username = currentIntent != null ? currentIntent.getStringExtra("username") : "Commuter";
                intentMap.putExtra("username", username);
                startActivity(intentMap);
            });
        }

        if (cardTerminals != null) {
            cardTerminals.setOnClickListener(v -> showTerminalsBottomSheet());
        }
    }

    private void showTerminalsBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_bus_terminals, null);
        bottomSheetDialog.setContentView(dialogView);

        View btnCloseDialog = dialogView.findViewById(R.id.btnCloseDialog);
        View btnDoneTerminals = dialogView.findViewById(R.id.btnDoneTerminals);

        if (btnCloseDialog != null) {
            btnCloseDialog.setOnClickListener(v -> bottomSheetDialog.dismiss());
        }
        if (btnDoneTerminals != null) {
            btnDoneTerminals.setOnClickListener(v -> bottomSheetDialog.dismiss());
        }

        bottomSheetDialog.show();
    }

    private void openAttractionExplorer() {
        Intent intent = new Intent(HomeActivity.this, AttractionExplorerActivity.class);
        Intent currentIntent = getIntent();
        String username = currentIntent != null ? currentIntent.getStringExtra("username") : "Commuter";
        intent.putExtra("username", username);
        startActivity(intent);
    }

    private void setupRouteCardListeners() {
        if (cardRoute04L != null) {
            cardRoute04L.setOnClickListener(v -> showRouteDetail("04L", "Lahug to Carbon Market",
                    "Gorordo Ave -> Fuente Osmeña -> Jones Ave -> Colon St -> Carbon Market",
                    "₱14.00 Base Fare (Traditional) / ₱17.00 (Modern)"));
        }
        if (cardRoute13C != null) {
            cardRoute13C.setOnClickListener(v -> showRouteDetail("13C", "Talamban to Colon Street",
                    "USC Talamban -> Banilad -> Ayala Center -> Ramos -> Colon Street",
                    "₱14.00 Base Fare (Traditional) / ₱17.00 (Modern)"));
        }
        if (cardRoute17B != null) {
            cardRoute17B.setOnClickListener(v -> showRouteDetail("17B", "Cebu IT Park to Carbon",
                    "Salinas Drive -> Gorordo Ave -> General Maxilom -> Colon St",
                    "₱14.00 Base Fare (Traditional) / ₱17.00 (Modern)"));
        }
    }

    private void showRouteDetail(String code, String name, String path, String fareInfo) {
        new AlertDialog.Builder(this)
                .setTitle("Route " + code + " - " + name)
                .setMessage("Stops & Landmarks:\n" + path + "\n\nEstimated Fare:\n" + fareInfo)
                .setPositiveButton("Calculate Exact Fare", (dialog, which) -> {
                    Intent intentFare = new Intent(HomeActivity.this, FareCalculatorActivity.class);
                    startActivity(intentFare);
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void filterRoutes(String query) {
        if (query.isEmpty()) {
            if (cardRoute04L != null) cardRoute04L.setVisibility(View.VISIBLE);
            if (cardRoute13C != null) cardRoute13C.setVisibility(View.VISIBLE);
            if (cardRoute17B != null) cardRoute17B.setVisibility(View.VISIBLE);
            return;
        }

        String lower = query.toLowerCase();

        if (cardRoute04L != null) {
            boolean match = lower.contains("04") || lower.contains("lahug") || lower.contains("carbon")
                    || lower.contains("gorordo") || lower.contains("fuente") || lower.contains("colon")
                    || lower.contains("cross") || lower.contains("basilica") || lower.contains("san pedro");
            cardRoute04L.setVisibility(match ? View.VISIBLE : View.GONE);
        }

        if (cardRoute13C != null) {
            boolean match = lower.contains("13") || lower.contains("talamban") || lower.contains("colon")
                    || lower.contains("banilad") || lower.contains("ayala") || lower.contains("usc");
            cardRoute13C.setVisibility(match ? View.VISIBLE : View.GONE);
        }

        if (cardRoute17B != null) {
            boolean match = lower.contains("17") || lower.contains("park") || lower.contains("it")
                    || lower.contains("carbon") || lower.contains("sugbo") || lower.contains("salinas");
            cardRoute17B.setVisibility(match ? View.VISIBLE : View.GONE);
        }
    }
}
