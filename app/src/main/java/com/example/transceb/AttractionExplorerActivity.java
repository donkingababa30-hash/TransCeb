package com.example.transceb;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class AttractionExplorerActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private EditText txtSearchAttraction;
    private WebView webViewOsmMap;
    private LinearLayout containerLandmarks;

    private CardView cardLandmarkDetail;
    private TextView tvDetailTitle;
    private TextView tvDetailMeta;
    private TextView tvDetailDesc;
    private AppCompatButton btnResetMap;

    private TextView catAll;
    private TextView catHeritage;
    private TextView catNature;
    private TextView catBeaches;
    private TextView catFood;

    private double userLat = 10.3157;
    private double userLon = 123.8854;

    private String currentCategory = "All";
    private String searchQuery = "";

    private Landmark selectedLandmark = null;

    private static class Landmark {
        String name;
        String category;
        double lat;
        double lon;
        String description;
        double distanceKm;

        Landmark(String name, String category, double lat, double lon, String description) {
            this.name = name;
            this.category = category;
            this.lat = lat;
            this.lon = lon;
            this.description = description;
            this.distanceKm = 0.0;
        }
    }

    private final List<Landmark> allLandmarks = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attraction_explorer);

        TextView lblUsernameTag = findViewById(R.id.lblUsernameTag);
        AppCompatButton btnBackHome = findViewById(R.id.btnBackHome);
        txtSearchAttraction = findViewById(R.id.txtSearchAttraction);
        webViewOsmMap = findViewById(R.id.webViewOsmMap);
        containerLandmarks = findViewById(R.id.containerLandmarks);

        cardLandmarkDetail = findViewById(R.id.cardLandmarkDetail);
        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailMeta = findViewById(R.id.tvDetailMeta);
        tvDetailDesc = findViewById(R.id.tvDetailDesc);
        btnResetMap = findViewById(R.id.btnResetMap);

        catAll = findViewById(R.id.catAll);
        catHeritage = findViewById(R.id.catHeritage);
        catNature = findViewById(R.id.catNature);
        catBeaches = findViewById(R.id.catBeaches);
        catFood = findViewById(R.id.catFood);

        Intent intent = getIntent();
        String passedUser = intent != null ? intent.getStringExtra("username") : null;
        String username = (passedUser != null && !passedUser.isEmpty()) ? passedUser : "admin";

        if (lblUsernameTag != null) {
            lblUsernameTag.setText(String.format(Locale.getDefault(), "User: @%s • Live Location & Cebu Landmarks", username));
        }

        if (btnBackHome != null) {
            btnBackHome.setOnClickListener(v -> {
                Intent homeIntent = new Intent(AttractionExplorerActivity.this, HomeActivity.class);
                homeIntent.putExtra("username", username);
                startActivity(homeIntent);
                finish();
            });
        }

        if (btnResetMap != null) {
            btnResetMap.setOnClickListener(v -> resetMapToUserLocation());
        }

        checkLocationPermissionAndFetch();

        updateMap(false, null, "", 0.0);

        fetchCebuLandmarksFromOverpassAPI();

        if (txtSearchAttraction != null) {
            txtSearchAttraction.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    searchQuery = s.toString().trim().toLowerCase(Locale.getDefault());
                    refreshLandmarksList();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        setupCategoryClickListeners();
    }

    private void resetMapToUserLocation() {
        selectedLandmark = null;
        if (cardLandmarkDetail != null) {
            cardLandmarkDetail.setVisibility(View.GONE);
        }
        updateMap(false, null, "", 0.0);
        Toast.makeText(this, "Reset map: showing your location (green pin).", Toast.LENGTH_SHORT).show();
    }

    private void addDefaultLandmarks() {
        if (allLandmarks.isEmpty()) {
            allLandmarks.add(new Landmark("Magellan's Cross", "Heritage", 10.2913, 123.9015, "Historic Christian cross planted by Portuguese and Spanish explorers."));
            allLandmarks.add(new Landmark("Basilica del Santo Niño", "Heritage", 10.2925, 123.9019, "Oldest Roman Catholic church in the Philippines founded in 1565."));
            allLandmarks.add(new Landmark("Fort San Pedro", "Heritage", 10.2929, 123.9077, "Military defense structure built by Spanish and Cebuano laborers."));
            allLandmarks.add(new Landmark("Casa Gorordo Museum", "Heritage", 10.2974, 123.9009, "Late 19th-century residence of the first Filipino bishop of Cebu."));
            allLandmarks.add(new Landmark("Tops Lookout, Busay", "Nature", 10.3702, 123.8643, "Scenic mountain viewpoint overlooking Metro Cebu and Mactan island."));
            allLandmarks.add(new Landmark("Sirao Garden", "Nature", 10.4005, 123.8752, "Famous floral paradise known as the 'Little Amsterdam of Cebu'."));
            allLandmarks.add(new Landmark("Kawasan Falls, Badian", "Nature", 9.8037, 123.3739, "Multi-tiered turquoise waterfalls nestled in the jungles of Badian."));
            allLandmarks.add(new Landmark("Mactan Shrine", "Beaches", 10.3128, 124.0117, "Historical park on Mactan Island honoring Lapu-Lapu and Magellan."));
            allLandmarks.add(new Landmark("Sugbo Mercado, IT Park", "Food", 10.3297, 123.9065, "Cebu's biggest weekend night market featuring local and international food."));
            allLandmarks.add(new Landmark("Carbon Market", "Food", 10.2936, 123.8931, "Oldest and largest farmer's market in Cebu City with vibrant local culture."));
        }
    }

    private void fetchCebuLandmarksFromOverpassAPI() {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                String overpassUrl = "https://overpass-api.de/api/interpreter?data=[out:json];node[tourism~%22attraction|viewpoint|museum|artwork|monument|historic%22](10.25,123.80,10.45,124.05);out%2060;";
                URL url = new URL(overpassUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "TransCebApp/1.0");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String lineRes;
                    while ((lineRes = reader.readLine()) != null) {
                        sb.append(lineRes);
                    }
                    reader.close();

                    JSONObject root = new JSONObject(sb.toString());
                    JSONArray elements = root.getJSONArray("elements");

                    List<Landmark> fetchedList = new ArrayList<>();
                    for (int i = 0; i < elements.length(); i++) {
                        JSONObject node = elements.getJSONObject(i);
                        if (node.has("lat") && node.has("lon") && node.has("tags")) {
                            double lat = node.getDouble("lat");
                            double lon = node.getDouble("lon");
                            JSONObject tags = node.getJSONObject("tags");
                            if (tags.has("name")) {
                                String name = tags.getString("name");
                                String tourism = tags.optString("tourism", tags.optString("historic", "attraction"));
                                String desc = tags.optString("description", tags.optString("wikipedia", tags.optString("addr:street", "OpenStreetMap Cebu Landmark")));
                                String cat = categorize(tourism);
                                fetchedList.add(new Landmark(name, cat, lat, lon, desc));
                            }
                        }
                    }

                    if (!fetchedList.isEmpty()) {
                        synchronized (allLandmarks) {
                            allLandmarks.clear();
                            allLandmarks.addAll(fetchedList);
                        }
                    }
                }
            } catch (Exception e) {

            }

            new Handler(Looper.getMainLooper()).post(() -> {
                addDefaultLandmarks();
                calculateDistancesAndSort();
                refreshLandmarksList();
            });
        });
    }

    private String categorize(String tag) {
        String lower = tag.toLowerCase(Locale.getDefault());
        if (lower.contains("museum") || lower.contains("historic") || lower.contains("monument") || lower.contains("artwork")) {
            return "Heritage";
        } else if (lower.contains("viewpoint") || lower.contains("attraction") || lower.contains("park")) {
            return "Nature";
        } else if (lower.contains("beach") || lower.contains("hotel") || lower.contains("resort")) {
            return "Beaches";
        } else if (lower.contains("market") || lower.contains("restaurant") || lower.contains("food")) {
            return "Food";
        }
        return "Heritage";
    }

    private void checkLocationPermissionAndFetch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            fetchUserLocation();
        }
    }

    private void fetchUserLocation() {
        try {
            LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (locationManager != null) {
                Location loc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (loc == null) {
                    loc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
                if (loc != null) {
                    userLat = loc.getLatitude();
                    userLon = loc.getLongitude();
                }
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Location access error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
        calculateDistancesAndSort();
        refreshLandmarksList();
        if (selectedLandmark != null) {
            loadRouteFromOSRM(selectedLandmark);
        } else {
            updateMap(false, null, "", 0.0);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchUserLocation();
                Toast.makeText(this, "Location permission granted! Showing nearest landmarks.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Location permission denied. Using default Cebu City center.", Toast.LENGTH_SHORT).show();
                calculateDistancesAndSort();
                refreshLandmarksList();
            }
        }
    }

    private void calculateDistancesAndSort() {
        synchronized (allLandmarks) {
            for (Landmark lm : allLandmarks) {
                lm.distanceKm = calculateDistance(userLat, userLon, lm.lat, lm.lon);
            }
            allLandmarks.sort(Comparator.comparingDouble(a -> a.distanceKm));
        }
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        double earthRadius = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    private void setupCategoryClickListeners() {
        View.OnClickListener listener = v -> {
            resetCategoryStyles();
            v.setBackgroundResource(R.drawable.btn_primary);
            if (v instanceof TextView) {
                ((TextView) v).setTextColor(ContextCompat.getColor(this, android.R.color.white));
            }

            if (v == catAll) currentCategory = "All";
            else if (v == catHeritage) currentCategory = "Heritage";
            else if (v == catNature) currentCategory = "Nature";
            else if (v == catBeaches) currentCategory = "Beaches";
            else if (v == catFood) currentCategory = "Food";

            refreshLandmarksList();
        };

        if (catAll != null) catAll.setOnClickListener(listener);
        if (catHeritage != null) catHeritage.setOnClickListener(listener);
        if (catNature != null) catNature.setOnClickListener(listener);
        if (catBeaches != null) catBeaches.setOnClickListener(listener);
        if (catFood != null) catFood.setOnClickListener(listener);
    }

    private void resetCategoryStyles() {
        TextView[] categories = {catAll, catHeritage, catNature, catBeaches, catFood};
        for (TextView tv : categories) {
            if (tv != null) {
                tv.setBackgroundResource(R.drawable.bg_input_field);
                tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            }
        }
    }

    private void refreshLandmarksList() {
        if (containerLandmarks == null) return;
        containerLandmarks.removeAllViews();

        List<Landmark> copyList;
        synchronized (allLandmarks) {
            copyList = new ArrayList<>(allLandmarks);
        }

        for (Landmark lm : copyList) {
            boolean matchesCategory = currentCategory.equals("All") || lm.category.equalsIgnoreCase(currentCategory);
            boolean matchesSearch = searchQuery.isEmpty() || lm.name.toLowerCase(Locale.getDefault()).contains(searchQuery) || lm.description.toLowerCase(Locale.getDefault()).contains(searchQuery);

            if (matchesCategory && matchesSearch) {
                CardView card = new CardView(this);
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                cardParams.setMargins(0, 0, 0, 10);
                card.setLayoutParams(cardParams);
                card.setRadius(14);
                card.setCardElevation(2f);
                card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_surface));
                card.setClickable(true);
                card.setFocusable(true);

                TypedValue tvAttr = new TypedValue();
                getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tvAttr, true);
                card.setForeground(AppCompatResources.getDrawable(this, tvAttr.resourceId));

                LinearLayout inner = new LinearLayout(this);
                inner.setOrientation(LinearLayout.VERTICAL);
                inner.setPadding(14, 14, 14, 14);

                TextView tvName = new TextView(this);
                tvName.setText(String.format(Locale.getDefault(), "%s (%.1f km away)", lm.name, lm.distanceKm));
                tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                tvName.setTextSize(18);
                tvName.setTypeface(null, android.graphics.Typeface.BOLD);

                TextView tvDesc = new TextView(this);
                tvDesc.setText(String.format(Locale.getDefault(), "Category: %s • %s", lm.category, lm.description));
                tvDesc.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                tvDesc.setTextSize(14);
                tvDesc.setSingleLine(true);
                tvDesc.setPadding(0, 4, 0, 0);

                inner.addView(tvName);
                inner.addView(tvDesc);
                card.addView(inner);

                card.setOnClickListener(v -> {
                    selectedLandmark = lm;
                    loadRouteFromOSRM(lm);
                    if (cardLandmarkDetail != null) {
                        cardLandmarkDetail.setVisibility(View.VISIBLE);
                        if (tvDetailTitle != null) {
                            tvDetailTitle.setText(lm.name);
                            tvDetailTitle.setTextSize(20);
                        }
                        if (tvDetailMeta != null) {
                            tvDetailMeta.setText(String.format(Locale.getDefault(), "Category: %s • Road Distance: %.2f km away", lm.category, lm.distanceKm));
                            tvDetailMeta.setTextSize(17);
                        }
                        if (tvDetailDesc != null) {
                            tvDetailDesc.setText(String.format(Locale.getDefault(), "%s\n\n%s", lm.description, getJeepneyRouteRecommendation(lm.name)));
                            tvDetailDesc.setTextSize(15);
                        }
                    }
                    Toast.makeText(this, "Navigating route to " + lm.name, Toast.LENGTH_SHORT).show();
                });

                containerLandmarks.addView(card);
            }
        }

        if (containerLandmarks.getChildCount() == 0) {
            TextView empty = new TextView(this);
            empty.setText(R.string.no_landmarks_found);
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(16, 20, 16, 20);
            containerLandmarks.addView(empty);
        }
    }

    private String getJeepneyRouteRecommendation(String name) {
        String lower = name.toLowerCase(Locale.getDefault());
        if (lower.contains("cross") || lower.contains("basilica") || lower.contains("san pedro") || lower.contains("carbon") || lower.contains("colon")) {
            return "Jeepney Routes: Ride 04L, 10M, or 62B (Alight near Colon St / Carbon Market terminal).";
        } else if (lower.contains("it park") || lower.contains("sugbo mercado")) {
            return "Jeepney Routes: Ride 17B, 17D, or CPTD (Direct drop-off at Cebu IT Park).";
        } else if (lower.contains("ayala") || lower.contains("usc") || lower.contains("talamban")) {
            return "Jeepney Routes: Ride 13C, 12L, or 04L (Alight near Ayala Center / Banilad).";
        } else if (lower.contains("tops") || lower.contains("sirao") || lower.contains("busay")) {
            return "Jeepney Routes: Take 04L to Lahug, then transfer to habal-habal or mountain taxi up to Busay.";
        } else if (lower.contains("mactan") || lower.contains("shrine")) {
            return "Jeepney Routes: Take 01K or MI-05A heading across Mactan Bridge.";
        }
        return "Jeepney Routes: Ride 04L, 13C, or 17B (Transfer at major hubs like Fuente Osmeña or IT Park).";
    }

    private void loadRouteFromOSRM(Landmark lm) {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<double[]> routeCoords = new ArrayList<>();
            double roadDistanceKm = lm.distanceKm;
            try {
                String osrmUrl = String.format(Locale.US, "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson", userLon, userLat, lm.lon, lm.lat);
                URL url = new URL(osrmUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "TransCebApp/1.0");
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);

                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String lineRes;
                    while ((lineRes = reader.readLine()) != null) {
                        sb.append(lineRes);
                    }
                    reader.close();

                    JSONObject root = new JSONObject(sb.toString());
                    JSONArray routes = root.getJSONArray("routes");
                    if (routes.length() > 0) {
                        JSONObject route = routes.getJSONObject(0);
                        roadDistanceKm = route.getDouble("distance") / 1000.0;
                        JSONObject geometry = route.getJSONObject("geometry");
                        JSONArray coords = geometry.getJSONArray("coordinates");
                        for (int i = 0; i < coords.length(); i++) {
                            JSONArray pt = coords.getJSONArray(i);
                            double lon = pt.getDouble(0);
                            double lat = pt.getDouble(1);
                            routeCoords.add(new double[]{lat, lon});
                        }
                    }
                }
            } catch (Exception e) {

            }

            if (routeCoords.isEmpty()) {
                routeCoords.add(new double[]{userLat, userLon});
                routeCoords.add(new double[]{userLat + (lm.lat - userLat) * 0.35, userLon + (lm.lon - userLon) * 0.4});
                routeCoords.add(new double[]{userLat + (lm.lat - userLat) * 0.7, userLon + (lm.lon - userLon) * 0.75});
                routeCoords.add(new double[]{lm.lat, lm.lon});
            }

            final double finalDist = roadDistanceKm;
            new Handler(Looper.getMainLooper()).post(() -> updateMap(true, routeCoords, lm.name, finalDist));
        });
    }

    private void updateMap(boolean hasLandmark, List<double[]> routeCoords, String lName, double lDist) {
        if (webViewOsmMap != null) {
            webViewOsmMap.getSettings().setJavaScriptEnabled(true);
            webViewOsmMap.getSettings().setDomStorageEnabled(true);

            StringBuilder coordsJs = new StringBuilder("[");
            if (routeCoords != null) {
                for (int i = 0; i < routeCoords.size(); i++) {
                    double[] pt = routeCoords.get(i);
                    coordsJs.append(String.format(Locale.US, "[%f, %f]", pt[0], pt[1]));
                    if (i < routeCoords.size() - 1) {
                        coordsJs.append(",");
                    }
                }
            }
            coordsJs.append("]");

            String html = String.format(Locale.getDefault(),
                    "<!DOCTYPE html>\n" +
                            "<html>\n" +
                            "<head>\n" +
                            "    <meta charset=\"utf-8\" />\n" +
                            "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                            "    <link rel=\"stylesheet\" href=\"https://unpkg.com/leaflet@1.9.4/dist/leaflet.css\" />\n" +
                            "    <script src=\"https://unpkg.com/leaflet@1.9.4/dist/leaflet.js\"></script>\n" +
                            "    <style>\n" +
                            "        html, body, #map { height: 100%%; margin: 0; padding: 0; background: #f0f2f5; }\n" +
                            "    </style>\n" +
                            "</head>\n" +
                            "<body>\n" +
                            "    <div id=\"map\"></div>\n" +
                            "    <script>\n" +
                            "        var map = L.map('map').setView([%f, %f], 14);\n" +
                            "        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {\n" +
                            "            maxZoom: 19,\n" +
                            "            attribution: '© OpenStreetMap'\n" +
                            "        }).addTo(map);\n" +
                            "\n" +
                            "        var greenIcon = L.icon({\n" +
                            "            iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-green.png',\n" +
                            "            shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',\n" +
                            "            iconSize: [25, 41],\n" +
                            "            iconAnchor: [12, 41],\n" +
                            "            popupAnchor: [1, -34],\n" +
                            "            shadowSize: [41, 41]\n" +
                            "        });\n" +
                            "\n" +
                            "        var redIcon = L.icon({\n" +
                            "            iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-red.png',\n" +
                            "            shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',\n" +
                            "            iconSize: [25, 41],\n" +
                            "            iconAnchor: [12, 41],\n" +
                            "            popupAnchor: [1, -34],\n" +
                            "            shadowSize: [41, 41]\n" +
                            "        });\n" +
                            "\n" +
                            "        var userMarker = L.marker([%f, %f], {icon: greenIcon}).addTo(map).bindPopup('<b>Your Location</b> (Green Pin)').openPopup();\n" +
                            "        var landmarkMarker = null;\n" +
                            "        var routeLine = null;\n" +
                            "\n" +
                            "        function showRoute(latlngs, title, dist) {\n" +
                            "            if (landmarkMarker) { map.removeLayer(landmarkMarker); }\n" +
                            "            if (routeLine) { map.removeLayer(routeLine); }\n" +
                            "            var endLatlng = latlngs[latlngs.length - 1];\n" +
                            "            landmarkMarker = L.marker(endLatlng, {icon: redIcon}).addTo(map).bindPopup('<b>' + title + '</b><br>Road Distance: ' + dist).openPopup();\n" +
                            "            routeLine = L.polyline(latlngs, {color: '#2196F3', weight: 6, opacity: 0.9}).addTo(map);\n" +
                            "            var bounds = L.latLngBounds(latlngs);\n" +
                            "            map.fitBounds(bounds, {padding: [50, 50]});\n" +
                            "        }\n" +
                            "\n" +
                            "        function resetMap() {\n" +
                            "            if (landmarkMarker) { map.removeLayer(landmarkMarker); landmarkMarker = null; }\n" +
                            "            if (routeLine) { map.removeLayer(routeLine); routeLine = null; }\n" +
                            "            map.setView([%f, %f], 14);\n" +
                            "            userMarker.openPopup();\n" +
                            "        }\n" +
                            "\n" +
                            "        if (%b) {\n" +
                            "            showRoute(%s, '%s', '%.2f km');\n" +
                            "        }\n" +
                            "    </script>\n" +
                            "</body>\n" +
                            "</html>",
                    userLat, userLon, userLat, userLon, userLat, userLon,
                    hasLandmark, coordsJs.toString(), lName, lDist);

            webViewOsmMap.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
        }
    }
}
