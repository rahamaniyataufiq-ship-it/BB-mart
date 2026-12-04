package com.biggboss.mart;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.*;
import com.google.firebase.database.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private static final String HELPLINE_NUMBER = "9278189704";
    private static final String STORE_WHATSAPP = "919278189704";
    private static final String STORE_UPI_ID = "8858819704@nyes";
    private static final String ADMIN_PIN = "1234";

    static class Product {
        String id, name, category, desc, imageUrl, rating;
        int price, mrp;
        boolean isLive;
        Product() {}
        Product(String id, String name, String category, int price, int mrp, String imageUrl, String desc, String rating, boolean isLive) {
            this.id = id; this.name = name; this.category = category;
            this.price = price; this.mrp = mrp;
            this.imageUrl = imageUrl; this.desc = desc; this.rating = rating;
            this.isLive = isLive;
        }
    }

    private final List<Product> allProducts = new ArrayList<>();
    private final Map<String, Integer> cart = new LinkedHashMap<>();
    private final Map<String, Bitmap> imageCache = new HashMap<>();
    private String selectedCategory = "All";
    private String searchQuery = "";
    private LinearLayout productContainer;
    private Button btnViewCart;
    private SharedPreferences prefs;
    private int logoTapCount = 0;

    private FirebaseAuth mAuth;
    private DatabaseReference dbProducts;
    private DatabaseReference dbOrders;
    private String verificationId = "";

    private static String img(String id) {
        return "https://images." + "unsplash.com" + "/photo-" + id + "?w=400";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#FFB300"));
        prefs = getSharedPreferences("BBMartLiveCloud", MODE_PRIVATE);

        mAuth = FirebaseAuth.getInstance();
        dbProducts = FirebaseDatabase.getInstance().getReference("bbmart_products");
        dbOrders = FirebaseDatabase.getInstance().getReference("bbmart_orders");

        if (mAuth.getCurrentUser() == null && !prefs.contains("cust_phone")) {
            showOtpLoginScreen();
        } else {
            buildMainStoreScreen();
        }
    }

    // 1. REAL SMS OTP VERIFICATION SCREEN
    private void showOtpLoginScreen() {
        LinearLayout loginRoot = new LinearLayout(this);
        loginRoot.setOrientation(LinearLayout.VERTICAL);
        loginRoot.setBackgroundColor(Color.parseColor("#FFC107"));
        loginRoot.setGravity(Gravity.CENTER);
        loginRoot.setPadding(52, 52, 52, 52);

        TextView badge = new TextView(this);
        badge.setText("BB MART");
        badge.setTextColor(Color.parseColor("#FFC107"));
        badge.setTextSize(30);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setPadding(44, 22, 44, 22);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A1A1A"));
        bg.setCornerRadius(28);
        badge.setBackground(bg);

        TextView welcome = new TextView(this);
        welcome.setText("\nWelcome to BB MART\nSecure OTP Verification");
        welcome.setGravity(Gravity.CENTER);
        welcome.setTextColor(Color.parseColor("#1A1A1A"));
        welcome.setTextSize(19);
        welcome.setTypeface(null, Typeface.BOLD);

        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(Color.WHITE);
        inputBg.setCornerRadius(16);

        EditText etName = new EditText(this);
        etName.setHint("Enter Your Full Name");
        etName.setBackground(inputBg);
        etName.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.setMargins(0, 28, 0, 18);
        etName.setLayoutParams(np);

        EditText etPhone = new EditText(this);
        etPhone.setHint("Enter 10-Digit Mobile Number");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etPhone.setBackground(inputBg);
        etPhone.setPadding(28, 24, 28, 24);

        EditText etOtp = new EditText(this);
        etOtp.setHint("Enter 6-Digit SMS OTP");
        etOtp.setInputType(InputType.TYPE_CLASS_NUMBER);
        etOtp.setBackground(inputBg);
        etOtp.setPadding(28, 24, 28, 24);
        etOtp.setVisibility(View.GONE);
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, -2);
        op.setMargins(0, 18, 0, 0);
        etOtp.setLayoutParams(op);

        Button btnAction = new Button(this);
        btnAction.setText("Send SMS OTP ➔");
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#1A1A1A"));
        btnBg.setCornerRadius(18);
        btnAction.setBackground(btnBg);
        btnAction.setTextColor(Color.parseColor("#FFC107"));
        btnAction.setTextSize(16);
        btnAction.setTypeface(null, Typeface.BOLD);
        btnAction.setPadding(36, 26, 36, 26);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, 28, 0, 0);
        btnAction.setLayoutParams(bp);

        btnAction.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            if (name.isEmpty() || phone.length() < 10) {
                Toast.makeText(this, "Enter valid Name & 10-digit Mobile Number", Toast.LENGTH_SHORT).show();
                return;
            }
            if (etOtp.getVisibility() == View.GONE) {
                btnAction.setEnabled(false);
                btnAction.setText("Sending OTP...");
                String fullPhone = phone.startsWith("+") ? phone : "+91" + phone;
                PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                    .setPhoneNumber(fullPhone)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(this)
                    .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                        @Override
                        public void onVerificationCompleted(@NonNull PhoneAuthCredential cred) {
                            signInWithCred(cred, name, phone);
                        }
                        @Override
                        public void onVerificationFailed(@NonNull FirebaseException e) {
                            btnAction.setEnabled(true);
                            btnAction.setText("Send SMS OTP ➔");
                            Toast.makeText(MainActivity.this, "OTP Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                        @Override
                        public void onCodeSent(@NonNull String verId, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                            verificationId = verId;
                            etOtp.setVisibility(View.VISIBLE);
                            btnAction.setEnabled(true);
                            btnAction.setText("Verify OTP & Login ✓");
                            Toast.makeText(MainActivity.this, "6-Digit OTP sent to " + fullPhone, Toast.LENGTH_SHORT).show();
                        }
                    }).build();
                PhoneAuthProvider.verifyPhoneNumber(options);
            } else {
                String code = etOtp.getText().toString().trim();
                if (code.length() < 6) {
                    Toast.makeText(this, "Enter 6-digit OTP", Toast.LENGTH_SHORT).show();
                    return;
                }
                btnAction.setEnabled(false);
                btnAction.setText("Verifying...");
                signInWithCred(PhoneAuthProvider.getCredential(verificationId, code), name, phone);
            }
        });

        loginRoot.addView(badge);
        loginRoot.addView(welcome);
        loginRoot.addView(etName);
        loginRoot.addView(etPhone);
        loginRoot.addView(etOtp);
        loginRoot.addView(btnAction);
        setContentView(loginRoot);
    }

    private void signInWithCred(PhoneAuthCredential cred, String name, String phone) {
        mAuth.signInWithCredential(cred).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                prefs.edit().putString("cust_name", name).putString("cust_phone", phone).apply();
                buildMainStoreScreen();
            } else {
                Toast.makeText(this, "Invalid OTP! Please try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // 2. LIVE CLOUD STORE INTERFACE
    private void buildMainStoreScreen() {
        String custName = prefs.getString("cust_name", "Customer");
        String custPhone = prefs.getString("cust_phone", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F1F3F6"));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.parseColor("#FFC107"));
        header.setPadding(24, 24, 24, 22);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView logoBadge = new TextView(this);
        logoBadge.setText("BB");
        logoBadge.setTextColor(Color.parseColor("#FFC107"));
        logoBadge.setTextSize(18);
        logoBadge.setTypeface(null, Typeface.BOLD);
        logoBadge.setPadding(18, 10, 18, 10);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(Color.parseColor("#1A1A1A"));
        badgeBg.setCornerRadius(16);
        logoBadge.setBackground(badgeBg);
        logoBadge.setOnClickListener(v -> {
            logoTapCount++;
            if (logoTapCount >= 5) {
                logoTapCount = 0;
                promptAdminPin();
            }
        });

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(14, 0, 0, 0);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        TextView title = new TextView(this);
        title.setText("BB MART");
        title.setTextColor(Color.parseColor("#1A1A1A"));
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);

        TextView userBar = new TextView(this);
        userBar.setText("✓ Verified: " + custName + " • " + custPhone);
        userBar.setTextColor(Color.parseColor("#1B5E20"));
        userBar.setTextSize(11);
        userBar.setTypeface(null, Typeface.BOLD);

        titleCol.addView(title);
        titleCol.addView(userBar);

        Button btnHelp = new Button(this);
        btnHelp.setText("📞 Help");
        btnHelp.setTextSize(11);
        btnHelp.setAllCaps(false);
        GradientDrawable helpBg = new GradientDrawable();
        helpBg.setColor(Color.WHITE);
        helpBg.setCornerRadius(14);
        btnHelp.setBackground(helpBg);
        btnHelp.setTextColor(Color.parseColor("#1A1A1A"));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, 82);
        hp.setMargins(0, 0, 10, 0);
        btnHelp.setLayoutParams(hp);
        btnHelp.setOnClickListener(v -> showHelplineDialog());

        Button btnOrders = new Button(this);
        btnOrders.setText("📦 Orders");
        btnOrders.setTextSize(11);
        btnOrders.setAllCaps(false);
        GradientDrawable ordBg = new GradientDrawable();
        ordBg.setColor(Color.parseColor("#1A1A1A"));
        ordBg.setCornerRadius(14);
        btnOrders.setBackground(ordBg);
        btnOrders.setTextColor(Color.WHITE);
        btnOrders.setLayoutParams(new LinearLayout.LayoutParams(-2, 82));
        btnOrders.setOnClickListener(v -> showCustomerOrdersDialog(custPhone));

        topBar.addView(logoBadge);
        topBar.addView(titleCol);
        topBar.addView(btnHelp);
        topBar.addView(btnOrders);

        EditText searchBox = new EditText(this);
        searchBox.setHint("🔍 Search for Shirts, Kurtis, Shoes, Watches...");
        searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(Color.BLACK);
        searchBox.setTextSize(14);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(Color.WHITE);
        searchBg.setCornerRadius(16);
        searchBox.setBackground(searchBg);
        searchBox.setPadding(24, 18, 24, 18);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 16, 0, 0);
        searchBox.setLayoutParams(sp);

        header.addView(topBar);
        header.addView(searchBox);
        root.addView(header);

        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setBackgroundColor(Color.WHITE);
        catScroll.setPadding(12, 14, 12, 14);

        LinearLayout catRow = new LinearLayout(this);
        String[] categories = {"All", "Men's Wear", "Girls' Wear", "Footwear", "Sunglasses", "Cosmetics", "Bags", "Lifestyle", "Kitchen"};
        for (String cat : categories) {
            Button b = new Button(this);
            b.setText(cat);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTypeface(null, Typeface.BOLD);
            GradientDrawable catBg = new GradientDrawable();
            catBg.setColor(Color.parseColor("#FFF8E1"));
            catBg.setCornerRadius(32);
            catBg.setStroke(2, Color.parseColor("#FFC107"));
            b.setBackground(catBg);
            b.setTextColor(Color.parseColor("#1A1A1A"));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, 80);
            bp.setMargins(8, 0, 8, 0);
            b.setLayoutParams(bp);
            b.setPadding(26, 0, 26, 0);
            b.setOnClickListener(v -> {
                selectedCategory = cat;
                renderProducts();
            });
            catRow.addView(b);
        }
        catScroll.addView(catRow);
        root.addView(catScroll);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout scrollBody = new LinearLayout(this);
        scrollBody.setOrientation(LinearLayout.VERTICAL);

        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bannerBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#1A1A1A"), Color.parseColor("#3E2723")}
        );
        bannerBg.setCornerRadius(20);
        banner.setBackground(bannerBg);
        banner.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams bnrLp = new LinearLayout.LayoutParams(-1, -2);
        bnrLp.setMargins(16, 16, 16, 8);
        banner.setLayoutParams(bnrLp);

        TextView bTitle = new TextView(this);
        bTitle.setText("⚡ BB MART BIG SAVING DAYS");
        bTitle.setTextColor(Color.parseColor("#FFC107"));
        bTitle.setTextSize(16);
        bTitle.setTypeface(null, Typeface.BOLD);

        TextView bSub = new TextView(this);
        bSub.setText("Up to 60% OFF • Free Delivery • 7 Days Easy Return • COD & UPI");
        bSub.setTextColor(Color.WHITE);
        bSub.setTextSize(11);
        bSub.setPadding(0, 6, 0, 0);

        banner.addView(bTitle);
        banner.addView(bSub);
        scrollBody.addView(banner);

        productContainer = new LinearLayout(this);
        productContainer.setOrientation(LinearLayout.VERTICAL);
        productContainer.setPadding(12, 8, 12, 20);
        scrollBody.addView(productContainer);

        scroll.addView(scrollBody);
        root.addView(scroll);

        btnViewCart = new Button(this);
        btnViewCart.setText("🛒 VIEW CART (0 ITEMS)  •  ₹0");
        btnViewCart.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnViewCart.setTextColor(Color.parseColor("#FFC107"));
        btnViewCart.setTextSize(15);
        btnViewCart.setTypeface(null, Typeface.BOLD);
        btnViewCart.setPadding(24, 28, 24, 28);
        btnViewCart.setOnClickListener(v -> showCartDialog());
        root.addView(btnViewCart);

        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().toLowerCase().trim();
                renderProducts();
            }
            public void afterTextChanged(Editable s) {}
        });

        setContentView(root);
        syncProductsFromCloud();
    }

    // REALTIME CLOUD SYNC (ALL PHONES UPDATE INSTANTLY)
    private void syncProductsFromCloud() {
        dbProducts.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    seedDefaultProductsToCloud();
                    return;
                }
                allProducts.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Product p = child.getValue(Product.class);
                    if (p != null) allProducts.add(p);
                }
                updateCartButton();
                renderProducts();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void seedDefaultProductsToCloud() {
        List<Product> defaults = Arrays.asList(
            new Product("p01", "Premium Cotton Casual Shirt", "Men's Wear", 499, 999, img("1596755094514-f87e34085b2c"), "Slim Fit • Pure Cotton", "4.5", false),
            new Product("p02", "Men's Slim Fit Denim Jeans", "Men's Wear", 799, 1499, img("1542272604-787c3835535d"), "Stretchable • Dark Indigo", "4.4", false),
            new Product("p03", "Classic Polo Collar T-Shirt", "Men's Wear", 399, 799, img("1521572163474-6864f9cf17ab"), "Breathable Pique Fabric", "4.3", false),
            new Product("p04", "Designer Printed Kurti Set", "Girls' Wear", 599, 1299, img("1583391733956-6c78276477e2"), "Soft Rayon • Festive Wear", "4.6", false),
            new Product("p05", "Stylish Women's Floral Top", "Girls' Wear", 399, 799, img("1564257631407-4deb1f99d992"), "Soft Georgette • Trendy", "4.3", false),
            new Product("p06", "Ethnic Anarkali Gown Dress", "Girls' Wear", 899, 1899, img("1595777457583-95e059d581b8"), "Party Wear • Premium Silk", "4.7", false),
            new Product("p07", "Air Cushion Running Shoes", "Footwear", 899, 1999, img("1542291026-7eec264c27ff"), "Ultra Lightweight • Comfort", "4.7", false),
            new Product("p08", "Men's Casual White Sneakers", "Footwear", 749, 1499, img("1525966222134-fcfa99b8ae77"), "Anti-Slip Sole • Stylish", "4.5", false),
            new Product("p09", "Women's Comfort Flat Sandals", "Footwear", 449, 899, img("1543163521-1bf539c55dd2"), "Soft Cushion • Daily Wear", "4.4", false),
            new Product("p10", "UV Protected Aviator Sunglasses", "Sunglasses", 299, 699, img("1511499767150-a48a237f0083"), "100% Polarized • Metal Frame", "4.4", false),
            new Product("p11", "Retro Square Black Wayfarer", "Sunglasses", 349, 799, img("1572635196237-14b3f281503f"), "UV400 Lens • Unisex Style", "4.5", false),
            new Product("p12", "Herbal Glow Facial & Care Kit", "Cosmetics", 349, 699, img("1596462502278-27bfdc403348"), "Natural Extracts • All Skin", "4.5", false),
            new Product("p13", "Matte Liquid Lipstick Combo", "Cosmetics", 299, 599, img("1586495777744-4413f21062fa"), "Long Lasting • Waterproof", "4.6", false),
            new Product("p14", "Vitamin C Face Serum 30ml", "Cosmetics", 279, 549, img("1620916566398-39f1143ab7be"), "Skin Brightening • Pure Glow", "4.4", false),
            new Product("p15", "Waterproof College Backpack", "Bags", 649, 1299, img("1553062407-98eeb64c6a62"), "30L Capacity • Laptop Sleeve", "4.6", false),
            new Product("p16", "Women's Stylish Leather Handbag", "Bags", 799, 1599, img("1584917865442-de89df76afd3"), "Spacious • Premium Finish", "4.5", false),
            new Product("p17", "Smart Fitness Watch Pro", "Lifestyle", 999, 2499, img("1523275335684-37898b6baf30"), "Heart Rate • 7 Days Battery", "4.5", false),
            new Product("p18", "Wireless Bluetooth Earbuds", "Lifestyle", 799, 1999, img("1590658268037-6bf12165a8df"), "Deep Bass • 24Hr Playtime", "4.6", false),
            new Product("p19", "Men's Classic Leather Wallet", "Lifestyle", 349, 699, img("1627123424574-724758594e93"), "RFID Protected • Gift Box", "4.4", false),
            new Product("p20", "Non-Stick Cookware Set (3 Pc)", "Kitchen", 1199, 2299, img("1584990347449-fd98bc063110"), "Induction Base • PFOA Free", "4.4", false),
            new Product("p21", "Stainless Steel Vacuum Flask", "Kitchen", 399, 799, img("1602143407151-7111542de6e8"), "24Hr Hot & Cold • 1 Litre", "4.6", false),
            new Product("p22", "Electric Mini Chopper & Mixer", "Kitchen", 549, 1099, img("1570222094114-d054a817e56b"), "USB Rechargeable • Fast Cut", "4.5", false)
        );
        for (Product p : defaults) {
            dbProducts.child(p.id).setValue(p);
        }
    }

    private Product findProductById(String id) {
        for (Product p : allProducts) if (p.id.equals(id)) return p;
        return null;
    }

    private void renderProducts() {
        productContainer.removeAllViews();
        List<Product> filtered = new ArrayList<>();
        Map<String, Integer> catCount = new HashMap<>();

        for (Product p : allProducts) {
            boolean matchSearch = searchQuery.isEmpty() || p.name.toLowerCase().contains(searchQuery) || p.category.toLowerCase().contains(searchQuery);
            if (!matchSearch) continue;

            if (selectedCategory.equals("All")) {
                int c = catCount.getOrDefault(p.category, 0);
                if (c < 2) {
                    filtered.add(p);
                    catCount.put(p.category, c + 1);
                }
            } else if (p.category.equalsIgnoreCase(selectedCategory)) {
                filtered.add(p);
            }
        }

        for (int i = 0; i < filtered.size(); i += 2) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            gridRow.setWeightSum(2f);
            gridRow.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));

            gridRow.addView(createProductCard(filtered.get(i)));

            if (i + 1 < filtered.size()) {
                gridRow.addView(createProductCard(filtered.get(i + 1)));
            } else {
                Space emptySpace = new Space(this);
                emptySpace.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                gridRow.addView(emptySpace);
            }
            productContainer.addView(gridRow);
        }
    }

    private MaterialCardView createProductCard(Product p) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(16);
        card.setCardElevation(3);
        card.setCardBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
        cp.setMargins(8, 8, 8, 8);
        card.setLayoutParams(cp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        FrameLayout imgFrame = new FrameLayout(this);
        imgFrame.setLayoutParams(new LinearLayout.LayoutParams(-1, 340));
        imgFrame.setBackgroundColor(Color.parseColor("#FFF8E1"));

        ImageView img = new ImageView(this);
        img.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadNetworkImage(p.imageUrl, img);

        int discount = (p.mrp > p.price) ? ((p.mrp - p.price) * 100 / p.mrp) : 20;
        TextView offBadge = new TextView(this);
        offBadge.setText(discount + "% OFF");
        offBadge.setTextColor(Color.WHITE);
        offBadge.setTextSize(10);
        offBadge.setTypeface(null, Typeface.BOLD);
        offBadge.setPadding(12, 6, 12, 6);
        GradientDrawable offBg = new GradientDrawable();
        offBg.setColor(Color.parseColor("#2E7D32"));
        offBg.setCornerRadius(8);
        offBadge.setBackground(offBg);
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(-2, -2);
        badgeLp.setMargins(12, 12, 0, 0);
        offBadge.setLayoutParams(badgeLp);

        imgFrame.addView(img);
        imgFrame.addView(offBadge);
        imgFrame.setOnClickListener(v -> showProductDetailDialog(p));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(16, 14, 16, 16);

        TextView pName = new TextView(this);
        pName.setText(p.name);
        pName.setTextSize(13);
        pName.setTypeface(null, Typeface.BOLD);
        pName.setTextColor(Color.parseColor("#1A1A1A"));
        pName.setMaxLines(2);
        pName.setEllipsize(TextUtils.TruncateAt.END);
        pName.setOnClickListener(v -> showProductDetailDialog(p));

        LinearLayout ratingRow = new LinearLayout(this);
        ratingRow.setOrientation(LinearLayout.HORIZONTAL);
        ratingRow.setGravity(Gravity.CENTER_VERTICAL);
        ratingRow.setPadding(0, 6, 0, 6);

        TextView ratePill = new TextView(this);
        ratePill.setText(p.rating + " ★");
        ratePill.setTextColor(Color.WHITE);
        ratePill.setTextSize(10);
        ratePill.setTypeface(null, Typeface.BOLD);
        ratePill.setPadding(10, 2, 10, 2);
        GradientDrawable rateBg = new GradientDrawable();
        rateBg.setColor(Color.parseColor("#388E3C"));
        rateBg.setCornerRadius(8);
        ratePill.setBackground(rateBg);

        TextView freeDel = new TextView(this);
        freeDel.setText("  Free Delivery");
        freeDel.setTextSize(10);
        freeDel.setTextColor(Color.DKGRAY);

        ratingRow.addView(ratePill);
        ratingRow.addView(freeDel);

        LinearLayout priceRow = new LinearLayout(this);
        priceRow.setOrientation(LinearLayout.HORIZONTAL);
        priceRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvPrice = new TextView(this);
        tvPrice.setText("₹" + p.price + " ");
        tvPrice.setTextSize(15);
        tvPrice.setTypeface(null, Typeface.BOLD);
        tvPrice.setTextColor(Color.parseColor("#1A1A1A"));

        TextView tvMrp = new TextView(this);
        tvMrp.setText("₹" + p.mrp);
        tvMrp.setTextSize(11);
        tvMrp.setTextColor(Color.GRAY);
        tvMrp.setPaintFlags(tvMrp.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

        priceRow.addView(tvPrice);
        priceRow.addView(tvMrp);

        int qty = cart.getOrDefault(p.id, 0);
        LinearLayout actionBox = new LinearLayout(this);
        actionBox.setOrientation(LinearLayout.HORIZONTAL);
        actionBox.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(-1, 78);
        actLp.setMargins(0, 12, 0, 0);
        actionBox.setLayoutParams(actLp);

        if (!p.isLive) {
            Button soonBtn = new Button(this);
            soonBtn.setText("⏳ COMING SOON");
            soonBtn.setTextSize(10);
            soonBtn.setTypeface(null, Typeface.BOLD);
            GradientDrawable soonBg = new GradientDrawable();
            soonBg.setColor(Color.parseColor("#E0E0E0"));
            soonBg.setCornerRadius(12);
            soonBtn.setBackground(soonBg);
            soonBtn.setTextColor(Color.parseColor("#616161"));
            soonBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
            soonBtn.setOnClickListener(v -> Toast.makeText(this, "यह प्रोडक्ट जल्द ही लाइव होने वाला है!", Toast.LENGTH_SHORT).show());
            actionBox.addView(soonBtn);
        } else if (qty == 0) {
            Button addBtn = new Button(this);
            addBtn.setText("+ ADD TO CART");
            addBtn.setTextSize(11);
            addBtn.setTypeface(null, Typeface.BOLD);
            GradientDrawable addBg = new GradientDrawable();
            addBg.setColor(Color.parseColor("#FFC107"));
            addBg.setCornerRadius(12);
            addBtn.setBackground(addBg);
            addBtn.setTextColor(Color.parseColor("#1A1A1A"));
            addBtn.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
            addBtn.setOnClickListener(v -> {
                cart.put(p.id, 1);
                updateCartButton();
                renderProducts();
            });
            actionBox.addView(addBtn);
        } else {
            GradientDrawable qtyBg = new GradientDrawable();
            qtyBg.setColor(Color.parseColor("#1A1A1A"));
            qtyBg.setCornerRadius(12);
            actionBox.setBackground(qtyBg);

            Button btnMinus = new Button(this);
            btnMinus.setText("−");
            btnMinus.setTextColor(Color.parseColor("#FFC107"));
            btnMinus.setTextSize(16);
            btnMinus.setBackgroundColor(Color.TRANSPARENT);
            btnMinus.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
            btnMinus.setOnClickListener(v -> {
                if (qty <= 1) cart.remove(p.id);
                else cart.put(p.id, qty - 1);
                updateCartButton();
                renderProducts();
            });

            TextView tvQty = new TextView(this);
            tvQty.setText(String.valueOf(qty));
            tvQty.setTextColor(Color.WHITE);
            tvQty.setTextSize(14);
            tvQty.setTypeface(null, Typeface.BOLD);
            tvQty.setGravity(Gravity.CENTER);
            tvQty.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));

            Button btnPlus = new Button(this);
            btnPlus.setText("+");
            btnPlus.setTextColor(Color.parseColor("#FFC107"));
            btnPlus.setTextSize(16);
            btnPlus.setBackgroundColor(Color.TRANSPARENT);
            btnPlus.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1f));
            btnPlus.setOnClickListener(v -> {
                cart.put(p.id, qty + 1);
                updateCartButton();
                renderProducts();
            });

            actionBox.addView(btnMinus);
            actionBox.addView(tvQty);
            actionBox.addView(btnPlus);
        }

        info.addView(pName);
        info.addView(ratingRow);
        info.addView(priceRow);
        info.addView(actionBox);

        col.addView(imgFrame);
        col.addView(info);
        card.addView(col);
        return card;
    }

    private void showProductDetailDialog(Product p) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 24, 32, 24);

        ImageView bigImg = new ImageView(this);
        bigImg.setLayoutParams(new LinearLayout.LayoutParams(-1, 460));
        bigImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadNetworkImage(p.imageUrl, bigImg);
        box.addView(bigImg);

        TextView details = new TextView(this);
        details.setText("\n" + p.name + "\nCategory: " + p.category + "  |  Rating: " + p.rating + " ★\n\nPrice: ₹" + p.price + " (MRP ₹" + p.mrp + ")\nDetails: " + p.desc + "\n\n✓ 7 Days Easy Replacement & Return\n✓ Cash on Delivery & Instant UPI Available");
        details.setTextSize(13);
        details.setTextColor(Color.parseColor("#1A1A1A"));
        box.addView(details);

        Spinner sizeSpinner = new Spinner(this);
        String[] sizes = {"Select Size: Free Size / Standard", "Size: S", "Size: M", "Size: L", "Size: XL"};
        sizeSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sizes));
        box.addView(sizeSpinner);

        AlertDialog.Builder dlg = new AlertDialog.Builder(this)
            .setTitle("Product Details")
            .setView(box)
            .setNegativeButton("Close", null);

        if (p.isLive) {
            dlg.setPositiveButton("🛒 Add to Cart", (d, w) -> {
                cart.put(p.id, cart.getOrDefault(p.id, 0) + 1);
                updateCartButton();
                renderProducts();
                Toast.makeText(this, p.name + " added to cart!", Toast.LENGTH_SHORT).show();
            });
        } else {
            dlg.setPositiveButton("⏳ Coming Soon", (d, w) -> Toast.makeText(this, "यह प्रोडक्ट जल्द ही लाइव होगा!", Toast.LENGTH_SHORT).show());
        }
        dlg.show();
    }

    private void loadNetworkImage(String urlStr, ImageView imageView) {
        if (imageCache.containsKey(urlStr)) {
            imageView.setImageBitmap(imageCache.get(urlStr));
            return;
        }
        imageView.setImageResource(android.R.drawable.ic_menu_gallery);
        new Thread(() -> {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.connect();
                InputStream input = conn.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(input);
                if (bmp != null) {
                    imageCache.put(urlStr, bmp);
                    runOnUiThread(() -> imageView.setImageBitmap(bmp));
                }
            } catch (Exception ignored) {}
        }).start();
    }

    private void showHelplineDialog() {
        new AlertDialog.Builder(this)
            .setTitle("📞 BB MART 24/7 Customer Care")
            .setMessage("Need help with your order, payment, or 7-day return?\n\n24/7 Helpline Number: " + HELPLINE_NUMBER + "\nOfficial UPI ID: " + STORE_UPI_ID)
            .setPositiveButton("📞 Call Now", (d, w) -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + HELPLINE_NUMBER))))
            .setNeutralButton("💬 WhatsApp Chat", (d, w) -> sendWhatsAppNotification("Hello BB MART Support, I need assistance with my order."))
            .setNegativeButton("Close", null)
            .show();
    }

    private void updateCartButton() {
        int count = 0, total = 0;
        for (Map.Entry<String, Integer> e : cart.entrySet()) {
            Product p = findProductById(e.getKey());
            if (p != null) {
                count += e.getValue();
                total += p.price * e.getValue();
            }
        }
        btnViewCart.setText("🛒 VIEW CART (" + count + " ITEMS)  •  ₹" + total);
    }

    private void showCartDialog() {
        if (cart.isEmpty()) {
            Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 20);

        StringBuilder summary = new StringBuilder();
        StringBuilder itemsList = new StringBuilder();
        int total = 0;
        for (Map.Entry<String, Integer> e : cart.entrySet()) {
            Product p = findProductById(e.getKey());
            if (p == null) continue;
            int sub = p.price * e.getValue();
            total += sub;
            String line = p.name + " x" + e.getValue() + " = ₹" + sub;
            summary.append("• ").append(line).append("\n");
            itemsList.append(line).append(", ");
        }
        summary.append("\nTotal Payable: ₹").append(total).append(" (Free Delivery)");

        TextView tvSummary = new TextView(this);
        tvSummary.setText(summary.toString());
        box.addView(tvSummary);

        EditText etAddress = new EditText(this);
        etAddress.setHint("Enter Full Delivery Address & Pincode");
        etAddress.setText(prefs.getString("cust_addr", ""));
        box.addView(etAddress);

        TextView tvPayTitle = new TextView(this);
        tvPayTitle.setText("\nSelect Payment Method:");
        tvPayTitle.setTypeface(null, Typeface.BOLD);
        box.addView(tvPayTitle);

        RadioGroup rgPayment = new RadioGroup(this);
        RadioButton rbCod = new RadioButton(this);
        rbCod.setText("💵 Cash on Delivery (COD)");
        rbCod.setId(101);
        rbCod.setChecked(true);

        RadioButton rbOnline = new RadioButton(this);
        rbOnline.setText("📲 Online Payment (UPI: " + STORE_UPI_ID + ")");
        rbOnline.setId(102);

        rgPayment.addView(rbCod);
        rgPayment.addView(rbOnline);
        box.addView(rgPayment);

        final int finalTotal = total;
        final String orderItems = itemsList.toString();
        new AlertDialog.Builder(this)
            .setTitle("🛒 Checkout - BB MART")
            .setView(box)
            .setPositiveButton("Confirm & Place Order", (d, w) -> {
                String cAddr = etAddress.getText().toString().trim();
                if (cAddr.isEmpty()) {
                    Toast.makeText(this, "Please enter Delivery Address!", Toast.LENGTH_SHORT).show();
                    return;
                }
                prefs.edit().putString("cust_addr", cAddr).apply();
                String cName = prefs.getString("cust_name", "");
                String cPhone = prefs.getString("cust_phone", "");
                String orderId = "BB" + (System.currentTimeMillis() % 100000);
                String date = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                String payMode = (rgPayment.getCheckedRadioButtonId() == 102) ? "Online UPI (" + STORE_UPI_ID + ")" : "Cash on Delivery (COD)";

                // SAVE ORDER DIRECTLY TO LIVE CLOUD DATABASE
                Map<String, Object> orderData = new HashMap<>();
                orderData.put("id", orderId);
                orderData.put("date", date);
                orderData.put("name", cName);
                orderData.put("phone", cPhone);
                orderData.put("addr", cAddr);
                orderData.put("items", orderItems);
                orderData.put("total", finalTotal);
                orderData.put("payMode", payMode);
                orderData.put("status", "Confirmed");
                dbOrders.child(orderId).setValue(orderData);

                cart.clear();
                updateCartButton();
                renderProducts();

                String msg = "🛍️ *NEW ORDER - BB MART*\nOrder ID: " + orderId + "\nDate: " + date +
                             "\nName: " + cName + " (" + cPhone + ")\nAddress: " + cAddr +
                             "\nItems: " + orderItems + "\nTotal: ₹" + finalTotal + "\nPayment: " + payMode;

                new AlertDialog.Builder(this)
                    .setTitle("✅ Order Placed! (" + orderId + ")")
                    .setMessage("Thank you " + cName + "!\nYour order is saved live in BB MART.\nTotal: ₹" + finalTotal + "\nPayment: " + payMode)
                    .setPositiveButton("💬 Send on WhatsApp", (d2, w2) -> sendWhatsAppNotification(msg))
                    .setNeutralButton("🧾 Share Invoice", (d2, w2) -> generateAndShareInvoice(orderId, date, cName, cPhone, cAddr, orderItems, finalTotal, payMode))
                    .setNegativeButton("Done", null)
                    .show();

                if (rgPayment.getCheckedRadioButtonId() == 102) {
                    try {
                        Uri upiUri = Uri.parse("upi://pay?pa=" + STORE_UPI_ID + "&pn=BB%20MART&am=" + finalTotal + "&cu=INR&tn=Order%20" + orderId);
                        startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW, upiUri), "Pay ₹" + finalTotal + " via UPI"));
                    } catch (Exception ignored) {}
                }
            })
            .setNeutralButton("Clear Cart", (d, w) -> {
                cart.clear();
                updateCartButton();
                renderProducts();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showCustomerOrdersDialog(String myPhone) {
        dbOrders.orderByChild("phone").equalTo(myPhone).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(MainActivity.this, "No orders placed yet!", Toast.LENGTH_SHORT).show();
                    return;
                }
                StringBuilder sb = new StringBuilder();
                for (DataSnapshot o : snapshot.getChildren()) {
                    sb.append("🧾 Order ID: ").append(o.child("id").getValue())
                      .append("\n📅 Date: ").append(o.child("date").getValue())
                      .append("\n📦 Items: ").append(o.child("items").getValue())
                      .append("\n💰 Total: ₹").append(o.child("total").getValue()).append(" (").append(o.child("payMode").getValue()).append(")")
                      .append("\n📍 Address: ").append(o.child("addr").getValue())
                      .append("\n────────────────────\n");
                }
                ScrollView sv = new ScrollView(MainActivity.this);
                TextView tv = new TextView(MainActivity.this);
                tv.setText(sb.toString());
                tv.setPadding(32, 24, 32, 24);
                sv.addView(tv);

                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("📦 My Live Orders - BB MART")
                    .setView(sv)
                    .setPositiveButton("Close", null)
                    .show();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void generateAndShareInvoice(String id, String date, String name, String phone, String addr, String items, int total, String payMode) {
        try {
            Bitmap bmp = Bitmap.createBitmap(700, 800, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(Color.WHITE);
            Paint paint = new Paint();
            paint.setColor(Color.BLACK);
            paint.setTextSize(28);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText("BB MART - OFFICIAL INVOICE", 40, 60, paint);

            paint.setTextSize(20);
            paint.setTypeface(Typeface.DEFAULT);
            canvas.drawText("Order ID: " + id, 40, 120, paint);
            canvas.drawText("Date: " + date, 40, 160, paint);
            canvas.drawText("Customer: " + name + " (" + phone + ")", 40, 200, paint);
            canvas.drawText("Address: " + addr, 40, 240, paint);
            canvas.drawText("Payment: " + payMode, 40, 280, paint);
            canvas.drawText("Items: " + items, 40, 340, paint);

            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(26);
            canvas.drawText("Total Paid: ₹" + total, 40, 420, paint);
            paint.setTextSize(18);
            canvas.drawText("24/7 Helpline: " + HELPLINE_NUMBER + " | 7 Days Easy Return", 40, 480, paint);

            File file = new File(getCacheDir(), "Invoice_" + id + ".png");
            FileOutputStream out = new FileOutputStream(file);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            out.close();

            Uri uri = FileProvider.getUriForFile(this, "com.biggboss.mart.fileprovider", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Share Invoice"));
        } catch (Exception e) {
            Toast.makeText(this, "Unable to share invoice", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendWhatsAppNotification(String message) {
        try {
            String base = "https://api." + "whatsapp.com" + "/send?phone=";
            String url = base + STORE_WHATSAPP + "&text=" + URLEncoder.encode(message, "UTF-8");
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "WhatsApp not installed!", Toast.LENGTH_SHORT).show();
        }
    }

    // LIVE CLOUD ADMIN PANEL (CONTROLS ALL USERS INSTANTLY + VIEW ALL ORDERS)
    private void promptAdminPin() {
        EditText etPin = new EditText(this);
        etPin.setHint("Enter Admin PIN");
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        new AlertDialog.Builder(this)
            .setTitle("🔐 BB MART Live Admin Panel")
            .setView(etPin)
            .setPositiveButton("Unlock", (d, w) -> {
                if (ADMIN_PIN.equals(etPin.getText().toString().trim())) {
                    showAdminManageProductsDialog();
                } else {
                    Toast.makeText(this, "Wrong Admin PIN!", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showAdminManageProductsDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 20, 24, 20);

        Button btnViewAllOrders = new Button(this);
        btnViewAllOrders.setText("📋 View All Live Customer Orders");
        btnViewAllOrders.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnViewAllOrders.setTextColor(Color.parseColor("#FFC107"));
        btnViewAllOrders.setTypeface(null, Typeface.BOLD);
        btnViewAllOrders.setOnClickListener(v -> showAllAdminOrdersDialog());
        root.addView(btnViewAllOrders);

        Button btnAddNew = new Button(this);
        btnAddNew.setText("➕ Add New Product to Live Store");
        btnAddNew.setBackgroundColor(Color.parseColor("#FFC107"));
        btnAddNew.setTextColor(Color.parseColor("#1A1A1A"));
        btnAddNew.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.setMargins(0, 12, 0, 12);
        btnAddNew.setLayoutParams(ap);
        btnAddNew.setOnClickListener(v -> showAdminAddProductDialog());
        root.addView(btnAddNew);

        TextView hint = new TextView(this);
        hint.setText("ON = Live on All Phones  |  OFF = Coming Soon:");
        hint.setTextSize(12);
        hint.setTypeface(null, Typeface.BOLD);
        hint.setPadding(0, 8, 0, 12);
        root.addView(hint);

        for (Product p : allProducts) {
            Switch sw = new Switch(this);
            sw.setText(p.name + " (₹" + p.price + ") [" + p.category + "]");
            sw.setChecked(p.isLive);
            sw.setPadding(0, 14, 0, 14);
            sw.setOnCheckedChangeListener((btn, checked) -> {
                p.isLive = checked;
                dbProducts.child(p.id).child("isLive").setValue(checked);
            });
            root.addView(sw);
