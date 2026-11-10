package com.example.transceb;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class AttractionExplorerActivity extends AppCompatActivity {

    private ImageButton btnLogout;
    private EditText txtSearchAttraction;
    private WebView webViewOsmMap;

    private TextView catAll;
    private TextView catHeritage;
    private TextView catNature;
    private TextView catBeaches;
    private TextView catFood;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attraction_explorer);

        TextView lblWelcomeUser = findViewById(R.id.lblWelcomeUser);
        TextView lblUsernameTag = findViewById(R.id.lblUsernameTag);
        btnLogout = findViewById(R.id.btnLogout);
        androidx.appcompat.widget.AppCompatButton btnExplorerLogout = findViewById(R.id.btnExplorerLogout);
        androidx.appcompat.widget.AppCompatButton btnBackHome = findViewById(R.id.btnBackHome);
        txtSearchAttraction = findViewById(R.id.txtSearchAttraction);
        webViewOsmMap = findViewById(R.id.webViewOsmMap);

        catAll = findViewById(R.id.catAll);
        catHeritage = findViewById(R.id.catHeritage);
        catNature = findViewById(R.id.catNature);
        catBeaches = findViewById(R.id.catBeaches);
        catFood = findViewById(R.id.catFood);

        Intent intent = getIntent();
        String passedUser = intent != null ? intent.getStringExtra("username") : null;
        String username = (passedUser != null && !passedUser.isEmpty()) ? passedUser : "admin";

        if (lblUsernameTag != null) {
            lblUsernameTag.setText(String.format("User: @%s • Cebu Landmarks & Map", username));
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> performLogout());
        }
        if (btnExplorerLogout != null) {
            btnExplorerLogout.setOnClickListener(v -> performLogout());
        }
        if (btnBackHome != null) {
            btnBackHome.setOnClickListener(v -> {
                Intent homeIntent = new Intent(AttractionExplorerActivity.this, HomeActivity.class);
                homeIntent.putExtra("username", username);
                startActivity(homeIntent);
                finish();
            });
        }

        if (webViewOsmMap != null) {
            webViewOsmMap.getSettings().setJavaScriptEnabled(true);
            webViewOsmMap.getSettings().setDomStorageEnabled(true);
            webViewOsmMap.loadUrl("https://www.openstreetmap.org/export/embed.html?bbox=123.80,10.25,123.98,10.40&layer=mapnik&marker=10.3157,123.8854");
        }

        if (txtSearchAttraction != null) {
            txtSearchAttraction.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String query = s.toString().trim();
                    if (!query.isEmpty()) {

                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        setupCategoryListeners();
    }

    private void setupCategoryListeners() {
        if (catAll != null) {
            catAll.setOnClickListener(v -> showAttractionDialog("All Cebu Attractions",
                    "• Magellan's Cross & Basilica del Santo Niño\n" +
                            "• Temple of Leah & Cebu Taoist Temple\n" +
                            "• Kawasan Falls & Moalboal Sardine Run\n" +
                            "• Mactan Shrine & Lapu-Lapu Monument\n" +
                            "• Carbon Market & Colon Heritage Street"));
        }
        if (catHeritage != null) {
            catHeritage.setOnClickListener(v -> showAttractionDialog("🏛️ Heritage & History",
                    "1. Magellan's Cross (Magallanes St)\n" +
                            "2. Basilica del Santo Niño (P. Burgos St)\n" +
                            "3. Fort San Pedro (Pier Area)\n" +
                            "4. Casa Gorordo Museum (Parian District)"));
        }
        if (catNature != null) {
            catNature.setOnClickListener(v -> showAttractionDialog("🌲 Nature & Views",
                    "1. Tops Lookout (Busay Hills)\n" +
                            "2. Sirao Garden (Little Amsterdam)\n" +
                            "3. Kawasan Falls (Badian)\n" +
                            "4. Osmeña Peak (Dalaguete)"));
        }
        if (catBeaches != null) {
            catBeaches.setOnClickListener(v -> showAttractionDialog("🏖️ Beaches & Islands",
                    "1. Mactan Island Resorts & Marine Sanctuaries\n" +
                            "2. Malapascua Island (Thresher Sharks)\n" +
                            "3. Bantayan Island (White Sand Beaches)\n" +
                            "4. Moalboal (Turtle Bay & Sardine Run)"));
        }
        if (catFood != null) {
            catFood.setOnClickListener(v -> showAttractionDialog("🍲 Markets & Food",
                    "1. Larsian BBQ (Fuente Osmeña)\n" +
                            "2. Carbon Night Market (Local Street Food)\n" +
                            "3. Sugbo Mercado (IT Park Food Night Market)\n" +
                            "4. CNT Lechon (Famous Cebu Lechon)"));
        }
    }

    private void showAttractionDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Explore on Map", (dialog, which) ->
                        Toast.makeText(this, "Centering map on selected landmarks...", Toast.LENGTH_SHORT).show())
                .setNegativeButton("Close", null)
                .show();
    }

    private void performLogout() {
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
}
