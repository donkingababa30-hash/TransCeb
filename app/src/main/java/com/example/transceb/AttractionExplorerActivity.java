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
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;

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
    private static final int INITIAL_DISPLAY_LIMIT = 4;

    private NestedScrollView scrollViewAttractions;
    private EditText txtSearchAttraction;
    private WebView webViewOsmMap;
    private LinearLayout containerLandmarks;
    private TextView tvLandmarkCount;
    private Button btnToggleExpand;

    private CardView cardLandmarkDetail;
    private TextView tvDetailTitle;
    private TextView tvDetailMeta;
    private TextView tvDetailDesc;
    private TextView tvDetailJeepneyRoute;
    private Button btnCalculateFareToSpot;
    private Button btnScrollToMap;
    private ImageButton btnCloseDetail;

    private TextView catAll;
    private TextView catHeritage;
    private TextView catNature;
    private TextView catFood;

    private double userLat = 10.3157;
    private double userLon = 123.8854;

    private String currentCategory = "All";
    private String searchQuery = "";

    private Landmark selectedLandmark = null;
    private boolean isMapInitialized = false;
    private boolean isExpanded = false;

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

        ImageButton btnBackToolbar = findViewById(R.id.btnBackToolbar);
        ImageButton btnHomeToolbar = findViewById(R.id.btnHomeToolbar);

        scrollViewAttractions = findViewById(R.id.scrollViewAttractions);
        txtSearchAttraction = findViewById(R.id.txtSearchAttraction);
        webViewOsmMap = findViewById(R.id.webViewOsmMap);
        containerLandmarks = findViewById(R.id.containerLandmarks);
        tvLandmarkCount = findViewById(R.id.tvLandmarkCount);
        btnToggleExpand = findViewById(R.id.btnToggleExpand);

        cardLandmarkDetail = findViewById(R.id.cardLandmarkDetail);
        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailMeta = findViewById(R.id.tvDetailMeta);
        tvDetailDesc = findViewById(R.id.tvDetailDesc);
        tvDetailJeepneyRoute = findViewById(R.id.tvDetailJeepneyRoute);
        btnCalculateFareToSpot = findViewById(R.id.btnCalculateFareToSpot);
        btnScrollToMap = findViewById(R.id.btnScrollToMap);
        btnCloseDetail = findViewById(R.id.btnCloseDetail);

        catAll = findViewById(R.id.catAll);
        catHeritage = findViewById(R.id.catHeritage);
        catNature = findViewById(R.id.catNature);
        catFood = findViewById(R.id.catFood);

        if (btnBackToolbar != null) {
            btnBackToolbar.setOnClickListener(v -> finish());
        }

        if (btnHomeToolbar != null) {
            btnHomeToolbar.setOnClickListener(v -> goHome());
        }

        if (btnCloseDetail != null) {
            btnCloseDetail.setOnClickListener(v -> {
                if (cardLandmarkDetail != null) {
                    cardLandmarkDetail.setVisibility(View.GONE);
                }
            });
        }

        if (btnCalculateFareToSpot != null) {
            btnCalculateFareToSpot.setOnClickListener(v -> {
                Intent fareIntent = new Intent(AttractionExplorerActivity.this, FareCalculatorActivity.class);
                if (selectedLandmark != null) {
                    fareIntent.putExtra("distance_km", selectedLandmark.distanceKm);
                    fareIntent.putExtra("landmark_name", selectedLandmark.name);
                }
                startActivity(fareIntent);
            });
        }

        if (btnScrollToMap != null) {
            btnScrollToMap.setOnClickListener(v -> {
                Intent mapIntent = new Intent(AttractionExplorerActivity.this, MapViewerActivity.class);
                if (selectedLandmark != null) {
                    mapIntent.putExtra("landmark_name", selectedLandmark.name);
                    mapIntent.putExtra("landmark_category", selectedLandmark.category);
                    mapIntent.putExtra("landmark_lat", selectedLandmark.lat);
                    mapIntent.putExtra("landmark_lon", selectedLandmark.lon);
                    mapIntent.putExtra("landmark_desc", selectedLandmark.description);
                }
                startActivity(mapIntent);
            });
        }

        if (btnToggleExpand != null) {
            btnToggleExpand.setOnClickListener(v -> {
                isExpanded = !isExpanded;
                refreshLandmarksList();
            });
        }

        addDefaultLandmarks();
        checkLocationPermissionAndFetch();
        initBaseMapHtml();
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

    private void goHome() {
        Intent intent = new Intent(AttractionExplorerActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void addDefaultLandmarks() {
        synchronized (allLandmarks) {
            if (allLandmarks.isEmpty()) {
                allLandmarks.add(new Landmark("Magellan's Cross", "Heritage", 10.2913, 123.9015, "Historic Christian cross planted by Portuguese and Spanish explorers in 1521."));
                allLandmarks.add(new Landmark("Basilica del Santo Niño", "Heritage", 10.2925, 123.9019, "Oldest Roman Catholic church in the Philippines founded in 1565."));
                allLandmarks.add(new Landmark("Fort San Pedro", "Heritage", 10.2929, 123.9077, "Military defense structure built by Spanish and Cebuano laborers."));
                allLandmarks.add(new Landmark("Casa Gorordo Museum", "Heritage", 10.2974, 123.9009, "Late 19th-century residence of the first Filipino bishop of Cebu."));
                allLandmarks.add(new Landmark("Tops Lookout, Busay", "Nature", 10.3702, 123.8643, "Scenic mountain viewpoint overlooking Metro Cebu and Mactan island."));
                allLandmarks.add(new Landmark("Sirao Garden", "Nature", 10.4005, 123.8752, "Famous floral paradise known as the 'Little Amsterdam of Cebu'."));
                allLandmarks.add(new Landmark("Temple of Leah", "Heritage", 10.3697, 123.8711, "Grand Roman-inspired shrine built in Busay."));
                allLandmarks.add(new Landmark("Taoist Temple", "Heritage", 10.3340, 123.8879, "Colorfully decorated Taoist temple located in Beverly Hills, Cebu."));
                allLandmarks.add(new Landmark("Kawasan Falls, Badian", "Nature", 9.8037, 123.3739, "Multi-tiered turquoise waterfalls in Badian."));
                allLandmarks.add(new Landmark("Mactan Shrine", "Heritage", 10.3128, 124.0117, "Historical park on Mactan Island honoring Lapu-Lapu and Magellan."));
                allLandmarks.add(new Landmark("Sugbo Mercado, IT Park", "Food", 10.3297, 123.9065, "Cebu's premier food market featuring local and international cuisine."));
                allLandmarks.add(new Landmark("Carbon Market", "Food", 10.2936, 123.8931, "Oldest and largest market in Cebu City with vibrant local culture."));
            }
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
                                String desc = tags.optString("description", tags.optString("wikipedia", tags.optString("addr:street", "Cebu Destination")));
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
            } catch (Exception ignored) {}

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
        } catch (SecurityException ignored) {}
        calculateDistancesAndSort();
        refreshLandmarksList();
        if (selectedLandmark != null) {
            loadRouteFromOSRM(selectedLandmark);
        } else if (isMapInitialized && webViewOsmMap != null) {
            webViewOsmMap.evaluateJavascript(String.format(Locale.US, "updateUserMarker(%f, %f);", userLat, userLon), null);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchUserLocation();
            } else {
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
            else if (v == catFood) currentCategory = "Food";

            refreshLandmarksList();
        };

        if (catAll != null) catAll.setOnClickListener(listener);
        if (catHeritage != null) catHeritage.setOnClickListener(listener);
        if (catNature != null) catNature.setOnClickListener(listener);
        if (catFood != null) catFood.setOnClickListener(listener);
    }

    private void resetCategoryStyles() {
        TextView[] categories = {catAll, catHeritage, catNature, catFood};
        for (TextView tv : categories) {
            if (tv != null) {
                tv.setBackgroundResource(R.drawable.btn_secondary);
                tv.setTextColor(ContextCompat.getColor(this, R.color.primary_brand));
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

        List<Landmark> filteredList = new ArrayList<>();
        for (Landmark lm : copyList) {
            boolean matchesCategory = currentCategory.equals("All") || lm.category.equalsIgnoreCase(currentCategory);
            boolean matchesSearch = searchQuery.isEmpty()
                    || lm.name.toLowerCase(Locale.getDefault()).contains(searchQuery)
                    || lm.description.toLowerCase(Locale.getDefault()).contains(searchQuery);

            if (matchesCategory && matchesSearch) {
                filteredList.add(lm);
            }
        }

        int totalCount = filteredList.size();

        if (tvLandmarkCount != null) {
            if (totalCount == 0) {
                tvLandmarkCount.setText("0 destinations");
            } else if (totalCount <= INITIAL_DISPLAY_LIMIT) {
                tvLandmarkCount.setText(String.format(Locale.getDefault(), "%d destinations", totalCount));
            } else if (!isExpanded) {
                tvLandmarkCount.setText(String.format(Locale.getDefault(), "%d of %d", INITIAL_DISPLAY_LIMIT, totalCount));
            } else {
                tvLandmarkCount.setText(String.format(Locale.getDefault(), "All %d", totalCount));
            }
        }

        if (btnToggleExpand != null) {
            if (totalCount <= INITIAL_DISPLAY_LIMIT) {
                btnToggleExpand.setVisibility(View.GONE);
            } else {
                btnToggleExpand.setVisibility(View.VISIBLE);
                if (!isExpanded) {
                    btnToggleExpand.setText(String.format(Locale.getDefault(), "View All Attractions (%d)", totalCount));
                    btnToggleExpand.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_expand_more, 0);
                } else {
                    btnToggleExpand.setText("Show Less");
                    btnToggleExpand.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_expand_less, 0);
                }
            }
        }

        List<Landmark> displayList = (!isExpanded && totalCount > INITIAL_DISPLAY_LIMIT)
                ? filteredList.subList(0, INITIAL_DISPLAY_LIMIT)
                : filteredList;

        for (Landmark lm : displayList) {
            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 8);
            card.setLayoutParams(cardParams);
            card.setRadius(14);
            card.setCardElevation(1f);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_surface));
            card.setClickable(true);
            card.setFocusable(true);

            TypedValue tvAttr = new TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tvAttr, true);
            card.setForeground(AppCompatResources.getDrawable(this, tvAttr.resourceId));

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.HORIZONTAL);
            inner.setPadding(12, 10, 12, 10);
            inner.setGravity(Gravity.CENTER_VERTICAL);

            // Thumbnail Icon Container
            FrameLayout thumbFrame = new FrameLayout(this);
            LinearLayout.LayoutParams thumbParams = new LinearLayout.LayoutParams(
                    dpToPx(44),
                    dpToPx(44)
            );
            thumbFrame.setLayoutParams(thumbParams);
            thumbFrame.setBackgroundResource(R.drawable.btn_secondary);

            ImageView ivIcon = new ImageView(this);
            int iconRes = R.drawable.ic_heritage;
            if (lm.category.equalsIgnoreCase("Nature")) {
                iconRes = R.drawable.ic_nature;
            } else if (lm.category.equalsIgnoreCase("Food") || lm.category.contains("Market")) {
                iconRes = R.drawable.ic_food;
            }
            ivIcon.setImageResource(iconRes);
            ivIcon.setColorFilter(ContextCompat.getColor(this, R.color.primary_brand));
            FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                    dpToPx(24),
                    dpToPx(24),
                    Gravity.CENTER
            );
            ivIcon.setLayoutParams(iconParams);
            thumbFrame.addView(ivIcon);

            // Middle Text Container
            LinearLayout textLayout = new LinearLayout(this);
            textLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );
            textParams.setMargins(dpToPx(12), 0, dpToPx(8), 0);
            textLayout.setLayoutParams(textParams);

            TextView tvName = new TextView(this);
            tvName.setText(lm.name);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvName.setTextSize(14.5f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setSingleLine(true);
            tvName.setEllipsize(TextUtils.TruncateAt.END);

            LinearLayout subLayout = new LinearLayout(this);
            subLayout.setOrientation(LinearLayout.HORIZONTAL);
            subLayout.setGravity(Gravity.CENTER_VERTICAL);
            subLayout.setPadding(0, 3, 0, 0);

            TextView tvCategoryTag = new TextView(this);
            tvCategoryTag.setText(lm.category);
            tvCategoryTag.setTextColor(ContextCompat.getColor(this, R.color.primary_brand));
            tvCategoryTag.setTextSize(11f);
            tvCategoryTag.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvDistance = new TextView(this);
            tvDistance.setText(String.format(Locale.getDefault(), "📍 %.1f km away", lm.distanceKm));
            tvDistance.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvDistance.setTextSize(11.5f);
            tvDistance.setPadding(dpToPx(8), 0, 0, 0);

            subLayout.addView(tvCategoryTag);
            subLayout.addView(tvDistance);

            textLayout.addView(tvName);
            textLayout.addView(subLayout);

            // Right Chevron Arrow
            ImageView ivChevron = new ImageView(this);
            ivChevron.setImageResource(R.drawable.ic_arrow_right);
            ivChevron.setColorFilter(ContextCompat.getColor(this, R.color.text_muted));
            LinearLayout.LayoutParams chevParams = new LinearLayout.LayoutParams(
                    dpToPx(18),
                    dpToPx(18)
            );
            ivChevron.setLayoutParams(chevParams);

            inner.addView(thumbFrame);
            inner.addView(textLayout);
            inner.addView(ivChevron);
            card.addView(inner);

            card.setOnClickListener(v -> {
                selectedLandmark = lm;
                loadRouteFromOSRM(lm);
                if (cardLandmarkDetail != null) {
                    cardLandmarkDetail.setVisibility(View.VISIBLE);
                    if (tvDetailTitle != null) {
                        tvDetailTitle.setText(lm.name);
                    }
                    if (tvDetailMeta != null) {
                        tvDetailMeta.setText(String.format(Locale.getDefault(), "%s • %.1f km away", lm.category, lm.distanceKm));
                    }
                    if (tvDetailDesc != null) {
                        tvDetailDesc.setText(lm.description);
                    }
                    if (tvDetailJeepneyRoute != null) {
                        tvDetailJeepneyRoute.setText(getJeepneyRouteRecommendation(lm.name));
                    }
                }
            });

            containerLandmarks.addView(card);
        }

        if (displayList.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No destinations found matching your search.");
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(16, 20, 16, 20);
            containerLandmarks.addView(empty);
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }

    private String getJeepneyRouteRecommendation(String name) {
        String lower = name.toLowerCase(Locale.getDefault());
        if (lower.contains("cross") || lower.contains("basilica") || lower.contains("san pedro") || lower.contains("carbon") || lower.contains("colon")) {
            return "Jeepney Routes: Take 04L, 10M, or 62B to Colon Street / Carbon Market.";
        } else if (lower.contains("it park") || lower.contains("sugbo mercado")) {
            return "Jeepney Routes: Take 17B, 17D, or CPTD to Cebu IT Park.";
        } else if (lower.contains("ayala") || lower.contains("usc") || lower.contains("talamban")) {
            return "Jeepney Routes: Take 13C, 12L, or 04L to Ayala / Banilad.";
        } else if (lower.contains("tops") || lower.contains("sirao") || lower.contains("busay") || lower.contains("leah")) {
            return "Jeepney Routes: Take 04L to Lahug, then transfer to habal-habal up to Busay.";
        }
        return "Jeepney Routes: Take 04L, 13C, or 17B via major hubs.";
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
            } catch (Exception ignored) {}

            if (routeCoords.isEmpty()) {
                routeCoords.add(new double[]{userLat, userLon});
                routeCoords.add(new double[]{lm.lat, lm.lon});
            }

            final double finalDist = roadDistanceKm;
            new Handler(Looper.getMainLooper()).post(() -> renderRouteOnMapJs(routeCoords, lm.name, finalDist));
        });
    }

    private void initBaseMapHtml() {
        if (webViewOsmMap != null && !isMapInitialized) {
            webViewOsmMap.getSettings().setJavaScriptEnabled(true);
            webViewOsmMap.getSettings().setDomStorageEnabled(true);
            webViewOsmMap.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    super.onPageFinished(view, url);
                    isMapInitialized = true;
                    if (selectedLandmark != null) {
                        loadRouteFromOSRM(selectedLandmark);
                    } else {
                        webViewOsmMap.evaluateJavascript(String.format(Locale.US, "updateUserMarker(%f, %f);", userLat, userLon), null);
                    }
                }
            });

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
                            "        var userMarker = L.marker([%f, %f], {icon: greenIcon}).addTo(map).bindPopup('<b>Your Location</b>').openPopup();\n" +
                            "        var landmarkMarker = null;\n" +
                            "        var routeLine = null;\n" +
                            "\n" +
                            "        function updateUserMarker(lat, lon) {\n" +
                            "            if (userMarker) { userMarker.setLatLng([lat, lon]); } else { userMarker = L.marker([lat, lon], {icon: greenIcon}).addTo(map); }\n" +
                            "            map.setView([lat, lon], 14);\n" +
                            "        }\n" +
                            "\n" +
                            "        function showRoute(latlngs, title, dist) {\n" +
                            "            if (landmarkMarker) { map.removeLayer(landmarkMarker); }\n" +
                            "            if (routeLine) { map.removeLayer(routeLine); }\n" +
                            "            var endLatlng = latlngs[latlngs.length - 1];\n" +
                            "            landmarkMarker = L.marker(endLatlng, {icon: redIcon}).addTo(map).bindPopup('<b>' + title + '</b><br>Distance: ' + dist).openPopup();\n" +
                            "            routeLine = L.polyline(latlngs, {color: '#0F6CBD', weight: 5, opacity: 0.9}).addTo(map);\n" +
                            "            var bounds = L.latLngBounds(latlngs);\n" +
                            "            map.fitBounds(bounds, {padding: [40, 40]});\n" +
                            "        }\n" +
                            "    </script>\n" +
                            "</body>\n" +
                            "</html>",
                    userLat, userLon, userLat, userLon);

            webViewOsmMap.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
        }
    }

    private void renderRouteOnMapJs(List<double[]> routeCoords, String lName, double lDist) {
        if (webViewOsmMap != null && isMapInitialized) {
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

            String escapedName = lName.replace("'", "\\'");
            String script = String.format(Locale.US, "showRoute(%s, '%s', '%.1f km');", coordsJs.toString(), escapedName, lDist);
            webViewOsmMap.evaluateJavascript(script, null);
        }
    }
}
