package com.biggboss.mart;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import com.google.android.material.card.MaterialCardView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {

    // BB MART Official Contact & Payment Details
    private static final String HELPLINE_NUMBER = "9278189704";
    private static final String STORE_WHATSAPP = "919278189704";
    private static final String STORE_UPI_ID = "8858819704@nyes";
    private static final String ADMIN_PIN = "1234";

    static class Product {
        String id, name, category, desc, emoji;
        int price, mrp;
        Product(String id, String name, String category, int price, int mrp, String emoji, String desc) {
            this.id = id; this.name = name; this.category = category;
            this.price = price; this.mrp = mrp;
            this.emoji = emoji; this.desc = desc;
        }
    }

    private final List<Product> allProducts = new ArrayList<>();
    private final Map<Product, Integer> cart = new LinkedHashMap<>();
    private String selectedCategory = "All";
    private String searchQuery = "";
    private LinearLayout productContainer;
    private Button btnViewCart;
    private SharedPreferences prefs;
    private int logoTapCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#FFB300"));
        prefs = getSharedPreferences("BBMartPrefs", MODE_PRIVATE);

        loadProductsFromStorage();

        if (!prefs.contains("cust_phone")) {
            showCustomerLoginScreen();
        } else {
            buildMainStoreScreen();
        }
    }

    // 1. CUSTOMER MOBILE NUMBER LOGIN SCREEN
    private void showCustomerLoginScreen() {
        LinearLayout loginRoot = new LinearLayout(this);
        loginRoot.setOrientation(LinearLayout.VERTICAL);
        loginRoot.setBackgroundColor(Color.parseColor("#FFC107"));
        loginRoot.setGravity(Gravity.CENTER);
        loginRoot.setPadding(48, 48, 48, 48);

        TextView badge = new TextView(this);
        badge.setText("BB MART");
        badge.setTextColor(Color.parseColor("#FFC107"));
        badge.setTextSize(28);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setPadding(36, 20, 36, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A1A1A"));
        bg.setCornerRadius(24);
        badge.setBackground(bg);

        TextView welcome = new TextView(this);
        welcome.setText("\nWelcome to BB MART\nCustomer Login");
        welcome.setGravity(Gravity.CENTER);
        welcome.setTextColor(Color.parseColor("#1A1A1A"));
        welcome.setTextSize(20);
        welcome.setTypeface(null, Typeface.BOLD);

        TextView policyNote = new TextView(this);
        policyNote.setText("✓ COD & Online UPI   ✓ 7 Days Return   ✓ 24/7 Help: " + HELPLINE_NUMBER);
        policyNote.setGravity(Gravity.CENTER);
        policyNote.setTextColor(Color.parseColor("#3E2723"));
        policyNote.setTextSize(11);
        policyNote.setPadding(0, 12, 0, 32);

        EditText etName = new EditText(this);
        etName.setHint("Enter Your Full Name");
        etName.setBackgroundColor(Color.WHITE);
        etName.setPadding(24, 24, 24, 24);

        EditText etPhone = new EditText(this);
        etPhone.setHint("Enter 10-Digit Mobile Number");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etPhone.setBackgroundColor(Color.WHITE);
        etPhone.setPadding(24, 24, 24, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 20, 0, 28);
        etPhone.setLayoutParams(lp);

        Button btnLogin = new Button(this);
        btnLogin.setText("Continue to Shopping ➔");
        btnLogin.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnLogin.setTextColor(Color.parseColor("#FFC107"));
        btnLogin.setTextSize(16);
        btnLogin.setTypeface(null, Typeface.BOLD);
        btnLogin.setPadding(24, 24, 24, 24);

        btnLogin.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            if (name.isEmpty() || phone.length() < 10) {
                Toast.makeText(this, "Please enter valid Name & 10-digit Mobile Number", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("cust_name", name).putString("cust_phone", phone).apply();
            buildMainStoreScreen();
        });

        loginRoot.addView(badge);
        loginRoot.addView(welcome);
        loginRoot.addView(policyNote);
        loginRoot.addView(etName);
        loginRoot.addView(etPhone);
        loginRoot.addView(btnLogin);
        setContentView(loginRoot);
    }

    // 2. MAIN STORE INTERFACE
    private void buildMainStoreScreen() {
        String custName = prefs.getString("cust_name", "Customer");
        String custPhone = prefs.getString("cust_phone", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#FFFDF5"));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.parseColor("#FFC107"));
        header.setPadding(24, 26, 24, 22);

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
        userBar.setText("Hi, " + custName + " (" + custPhone + ")");
        userBar.setTextColor(Color.parseColor("#3E2723"));
        userBar.setTextSize(11);
        userBar.setTypeface(null, Typeface.BOLD);

        titleCol.addView(title);
        titleCol.addView(userBar);

        Button btnHelp = new Button(this);
        btnHelp.setText("📞 24/7 Help");
        btnHelp.setTextSize(10);
        btnHelp.setAllCaps(false);
        btnHelp.setBackgroundColor(Color.WHITE);
        btnHelp.setTextColor(Color.parseColor("#1A1A1A"));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, 85);
        hp.setMargins(0, 0, 10, 0);
        btnHelp.setLayoutParams(hp);
        btnHelp.setOnClickListener(v -> showHelplineDialog());

        Button btnOrders = new Button(this);
        btnOrders.setText("🧾 Orders");
        btnOrders.setTextSize(10);
        btnOrders.setAllCaps(false);
        btnOrders.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnOrders.setTextColor(Color.WHITE);
        btnOrders.setLayoutParams(new LinearLayout.LayoutParams(-2, 85));
        btnOrders.setOnClickListener(v -> showCustomerOrdersDialog());

        topBar.addView(logoBadge);
        topBar.addView(titleCol);
        topBar.addView(btnHelp);
        topBar.addView(btnOrders);

        EditText searchBox = new EditText(this);
        searchBox.setHint("🔍 Search Shirt, Kurti, Shoes, Bag, Kitchen...");
        searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(Color.BLACK);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(Color.WHITE);
        searchBg.setCornerRadius(22);
        searchBg.setStroke(2, Color.parseColor("#1A1A1A"));
        searchBox.setBackground(searchBg);
        searchBox.setPadding(24, 16, 24, 16);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 16, 0, 0);
        searchBox.setLayoutParams(sp);

        TextView returnBanner = new TextView(this);
        returnBanner.setText("🛡️ 7 Days Easy Return  |  💵 COD & 📲 UPI  |  📞 24/7: " + HELPLINE_NUMBER);
        returnBanner.setTextColor(Color.parseColor("#1A1A1A"));
        returnBanner.setTextSize(10);
        returnBanner.setTypeface(null, Typeface.BOLD);
        returnBanner.setGravity(Gravity.CENTER);
        returnBanner.setPadding(0, 10, 0, 0);

        header.addView(topBar);
        header.addView(searchBox);
        header.addView(returnBanner);
        root.addView(header);

        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setBackgroundColor(Color.parseColor("#FFF8E1"));
        catScroll.setPadding(14, 14, 14, 14);

        LinearLayout catRow = new LinearLayout(this);
        String[] categories = {"All", "Men's Wear", "Girls' Wear", "Footwear", "Sunglasses", "Cosmetics", "Bags", "Lifestyle", "Kitchen"};
        for (String cat : categories) {
            Button b = new Button(this);
            b.setText(cat);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTypeface(null, Typeface.BOLD);
            GradientDrawable catBg = new GradientDrawable();
            catBg.setColor(Color.parseColor("#FFECB3"));
            catBg.setCornerRadius(28);
            catBg.setStroke(2, Color.parseColor("#FFB300"));
            b.setBackground(catBg);
            b.setTextColor(Color.parseColor("#1A1A1A"));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, 85);
            bp.setMargins(8, 0, 8, 0);
            b.setLayoutParams(bp);
            b.setPadding(24, 0, 24, 0);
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
        productContainer = new LinearLayout(this);
        productContainer.setOrientation(LinearLayout.VERTICAL);
        productContainer.setPadding(18, 14, 18, 18);
        scroll.addView(productContainer);
        root.addView(scroll);

        btnViewCart = new Button(this);
        btnViewCart.setText("🛒 View Cart (0 Items) - ₹0");
        btnViewCart.setBackgroundColor(Color.parseColor("#FFC107"));
        btnViewCart.setTextColor(Color.parseColor("#1A1A1A"));
        btnViewCart.setTextSize(16);
        btnViewCart.setTypeface(null, Typeface.BOLD);
        btnViewCart.setPadding(24, 26, 24, 26);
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
        renderProducts();
    }

    private void showHelplineDialog() {
        new AlertDialog.Builder(this)
            .setTitle("📞 BB MART 24/7 Customer Care")
            .setMessage("Need help with your order, payment, or 7-day return?\n\n24/7 Helpline Number: " + HELPLINE_NUMBER + "\nOfficial UPI ID: " + STORE_UPI_ID)
            .setPositiveButton("📞 Call Now", (d, w) -> {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + HELPLINE_NUMBER)));
            })
            .setNeutralButton("💬 WhatsApp Chat", (d, w) -> {
                sendWhatsAppNotification("Hello BB MART Support, I need assistance with my order.");
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void renderProducts() {
        productContainer.removeAllViews();
        for (Product p : allProducts) {
            boolean matchCat = selectedCategory.equals("All") || p.category.equalsIgnoreCase(selectedCategory);
            boolean matchSearch = searchQuery.isEmpty() || p.name.toLowerCase().contains(searchQuery) || p.category.toLowerCase().contains(searchQuery);
            if (!matchCat || !matchSearch) continue;

            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(18);
            card.setCardElevation(4);
            card.setStrokeWidth(2);
            card.setStrokeColor(Color.parseColor("#FFE082"));
            card.setCardBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.setMargins(0, 0, 0, 18);
            card.setLayoutParams(cp);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(22, 22, 22, 22);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView icon = new TextView(this);
            icon.setText(p.emoji);
            icon.setTextSize(34);
            icon.setPadding(0, 0, 20, 0);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            TextView pName = new TextView(this);
            pName.setText(p.name);
            pName.setTextSize(15);
            pName.setTypeface(null, Typeface.BOLD);
            pName.setTextColor(Color.parseColor("#1A1A1A"));

            TextView pDesc = new TextView(this);
            pDesc.setText(p.category + " • " + p.desc);
            pDesc.setTextSize(12);
            pDesc.setTextColor(Color.DKGRAY);

            TextView pReturn = new TextView(this);
            pReturn.setText("🔄 7 Days Return  |  COD & UPI");
            pReturn.setTextSize(11);
            pReturn.setTextColor(Color.parseColor("#E65100"));

            TextView pPrice = new TextView(this);
            pPrice.setText("₹" + p.price + "  (MRP ₹" + p.mrp + ")");
            pPrice.setTextSize(14);
            pPrice.setTypeface(null, Typeface.BOLD);
            pPrice.setTextColor(Color.parseColor("#2E7D32"));

            info.addView(pName);
            info.addView(pDesc);
            info.addView(pReturn);
            info.addView(pPrice);

            Button addBtn = new Button(this);
            int qty = cart.getOrDefault(p, 0);
            addBtn.setText(qty == 0 ? "+ Add" : "Added (" + qty + ")");
            addBtn.setTypeface(null, Typeface.BOLD);
            addBtn.setBackgroundColor(qty == 0 ? Color.parseColor("#FFC107") : Color.parseColor("#1A1A1A"));
            addBtn.setTextColor(qty == 0 ? Color.parseColor("#1A1A1A") : Color.parseColor("#FFC107"));
            addBtn.setTextSize(12);
            addBtn.setOnClickListener(v -> {
                cart.put(p, cart.getOrDefault(p, 0) + 1);
                updateCartButton();
                renderProducts();
            });

            row.addView(icon);
            row.addView(info);
            row.addView(addBtn);
            card.addView(row);
            productContainer.addView(card);
        }
    }

    private void updateCartButton() {
        int count = 0, total = 0;
        for (Map.Entry<Product, Integer> e : cart.entrySet()) {
            count += e.getValue();
            total += e.getKey().price * e.getValue();
        }
        btnViewCart.setText("🛒 View Cart (" + count + " Items) - ₹" + total);
    }

    // 3. CHECKOUT & INVOICE GENERATION
    private void showCartDialog() {
        if (cart.isEmpty()) {
            Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 20);

        StringBuilder summary = new StringBuilder();
        StringBuilder picsBuilder = new StringBuilder();
        int total = 0;
        for (Map.Entry<Product, Integer> e : cart.entrySet()) {
            int sub = e.getKey().price * e.getValue();
            total += sub;
            picsBuilder.append(e.getKey().emoji).append(" ");
            summary.append(e.getKey().emoji).append(" ").append(e.getKey().name)
                   .append(" x").append(e.getValue()).append(" = ₹").append(sub).append("\n");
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
        final String orderPics = picsBuilder.toString().trim();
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
                String date = new SimpleDateFormat("dd MMM yypackage com.biggboss.mart;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import com.google.android.material.card.MaterialCardView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {

    // BB MART Official Contact & Payment Details
    private static final String HELPLINE_NUMBER = "9278189704";
    private static final String STORE_WHATSAPP = "919278189704";
    private static final String STORE_UPI_ID = "8858819704@nyes";
    private static final String ADMIN_PIN = "1234";

    static class Product {
        String id, name, category, desc, emoji;
        int price, mrp;
        Product(String id, String name, String category, int price, int mrp, String emoji, String desc) {
            this.id = id; this.name = name; this.category = category;
            this.price = price; this.mrp = mrp;
            this.emoji = emoji; this.desc = desc;
        }
    }

    private final List<Product> allProducts = new ArrayList<>();
    private final Map<Product, Integer> cart = new LinkedHashMap<>();
    private String selectedCategory = "All";
    private String searchQuery = "";
    private LinearLayout productContainer;
    private Button btnViewCart;
    private SharedPreferences prefs;
    private int logoTapCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#FFB300"));
        prefs = getSharedPreferences("BBMartPrefs", MODE_PRIVATE);

        loadProductsFromStorage();

        if (!prefs.contains("cust_phone")) {
            showCustomerLoginScreen();
        } else {
            buildMainStoreScreen();
        }
    }

    // 1. CUSTOMER MOBILE NUMBER LOGIN SCREEN
    private void showCustomerLoginScreen() {
        LinearLayout loginRoot = new LinearLayout(this);
        loginRoot.setOrientation(LinearLayout.VERTICAL);
        loginRoot.setBackgroundColor(Color.parseColor("#FFC107"));
        loginRoot.setGravity(Gravity.CENTER);
        loginRoot.setPadding(48, 48, 48, 48);

        TextView badge = new TextView(this);
        badge.setText("BB MART");
        badge.setTextColor(Color.parseColor("#FFC107"));
        badge.setTextSize(28);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setPadding(36, 20, 36, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A1A1A"));
        bg.setCornerRadius(24);
        badge.setBackground(bg);

        TextView welcome = new TextView(this);
        welcome.setText("\nWelcome to BB MART\nCustomer Login");
        welcome.setGravity(Gravity.CENTER);
        welcome.setTextColor(Color.parseColor("#1A1A1A"));
        welcome.setTextSize(20);
        welcome.setTypeface(null, Typeface.BOLD);

        TextView policyNote = new TextView(this);
        policyNote.setText("✓ COD & Online UPI   ✓ 7 Days Return   ✓ 24/7 Help: " + HELPLINE_NUMBER);
        policyNote.setGravity(Gravity.CENTER);
        policyNote.setTextColor(Color.parseColor("#3E2723"));
        policyNote.setTextSize(11);
        policyNote.setPadding(0, 12, 0, 32);

        EditText etName = new EditText(this);
        etName.setHint("Enter Your Full Name");
        etName.setBackgroundColor(Color.WHITE);
        etName.setPadding(24, 24, 24, 24);

        EditText etPhone = new EditText(this);
        etPhone.setHint("Enter 10-Digit Mobile Number");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        etPhone.setBackgroundColor(Color.WHITE);
        etPhone.setPadding(24, 24, 24, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 20, 0, 28);
        etPhone.setLayoutParams(lp);

        Button btnLogin = new Button(this);
        btnLogin.setText("Continue to Shopping ➔");
        btnLogin.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnLogin.setTextColor(Color.parseColor("#FFC107"));
        btnLogin.setTextSize(16);
        btnLogin.setTypeface(null, Typeface.BOLD);
        btnLogin.setPadding(24, 24, 24, 24);

        btnLogin.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            if (name.isEmpty() || phone.length() < 10) {
                Toast.makeText(this, "Please enter valid Name & 10-digit Mobile Number", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("cust_name", name).putString("cust_phone", phone).apply();
            buildMainStoreScreen();
        });

        loginRoot.addView(badge);
        loginRoot.addView(welcome);
        loginRoot.addView(policyNote);
        loginRoot.addView(etName);
        loginRoot.addView(etPhone);
        loginRoot.addView(btnLogin);
        setContentView(loginRoot);
    }

    // 2. MAIN STORE INTERFACE
    private void buildMainStoreScreen() {
        String custName = prefs.getString("cust_name", "Customer");
        String custPhone = prefs.getString("cust_phone", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#FFFDF5"));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.parseColor("#FFC107"));
        header.setPadding(24, 26, 24, 22);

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
        userBar.setText("Hi, " + custName + " (" + custPhone + ")");
        userBar.setTextColor(Color.parseColor("#3E2723"));
        userBar.setTextSize(11);
        userBar.setTypeface(null, Typeface.BOLD);

        titleCol.addView(title);
        titleCol.addView(userBar);

        Button btnHelp = new Button(this);
        btnHelp.setText("📞 24/7 Help");
        btnHelp.setTextSize(10);
        btnHelp.setAllCaps(false);
        btnHelp.setBackgroundColor(Color.WHITE);
        btnHelp.setTextColor(Color.parseColor("#1A1A1A"));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, 85);
        hp.setMargins(0, 0, 10, 0);
        btnHelp.setLayoutParams(hp);
        btnHelp.setOnClickListener(v -> showHelplineDialog());

        Button btnOrders = new Button(this);
        btnOrders.setText("🧾 Orders");
        btnOrders.setTextSize(10);
        btnOrders.setAllCaps(false);
        btnOrders.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnOrders.setTextColor(Color.WHITE);
        btnOrders.setLayoutParams(new LinearLayout.LayoutParams(-2, 85));
        btnOrders.setOnClickListener(v -> showCustomerOrdersDialog());

        topBar.addView(logoBadge);
        topBar.addView(titleCol);
        topBar.addView(btnHelp);
        topBar.addView(btnOrders);

        EditText searchBox = new EditText(this);
        searchBox.setHint("🔍 Search Shirt, Kurti, Shoes, Bag, Kitchen...");
        searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(Color.BLACK);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(Color.WHITE);
        searchBg.setCornerRadius(22);
        searchBg.setStroke(2, Color.parseColor("#1A1A1A"));
        searchBox.setBackground(searchBg);
        searchBox.setPadding(24, 16, 24, 16);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 16, 0, 0);
        searchBox.setLayoutParams(sp);

        TextView returnBanner = new TextView(this);
        returnBanner.setText("🛡️ 7 Days Easy Return  |  💵 COD & 📲 UPI  |  📞 24/7: " + HELPLINE_NUMBER);
        returnBanner.setTextColor(Color.parseColor("#1A1A1A"));
        returnBanner.setTextSize(10);
        returnBanner.setTypeface(null, Typeface.BOLD);
        returnBanner.setGravity(Gravity.CENTER);
        returnBanner.setPadding(0, 10, 0, 0);

        header.addView(topBar);
        header.addView(searchBox);
        header.addView(returnBanner);
        root.addView(header);

        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setBackgroundColor(Color.parseColor("#FFF8E1"));
        catScroll.setPadding(14, 14, 14, 14);

        LinearLayout catRow = new LinearLayout(this);
        String[] categories = {"All", "Men's Wear", "Girls' Wear", "Footwear", "Sunglasses", "Cosmetics", "Bags", "Lifestyle", "Kitchen"};
        for (String cat : categories) {
            Button b = new Button(this);
            b.setText(cat);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTypeface(null, Typeface.BOLD);
            GradientDrawable catBg = new GradientDrawable();
            catBg.setColor(Color.parseColor("#FFECB3"));
            catBg.setCornerRadius(28);
            catBg.setStroke(2, Color.parseColor("#FFB300"));
            b.setBackground(catBg);
            b.setTextColor(Color.parseColor("#1A1A1A"));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, 85);
            bp.setMargins(8, 0, 8, 0);
            b.setLayoutParams(bp);
            b.setPadding(24, 0, 24, 0);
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
        productContainer = new LinearLayout(this);
        productContainer.setOrientation(LinearLayout.VERTICAL);
        productContainer.setPadding(18, 14, 18, 18);
        scroll.addView(productContainer);
        root.addView(scroll);

        btnViewCart = new Button(this);
        btnViewCart.setText("🛒 View Cart (0 Items) - ₹0");
        btnViewCart.setBackgroundColor(Color.parseColor("#FFC107"));
        btnViewCart.setTextColor(Color.parseColor("#1A1A1A"));
        btnViewCart.setTextSize(16);
        btnViewCart.setTypeface(null, Typeface.BOLD);
        btnViewCart.setPadding(24, 26, 24, 26);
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
        renderProducts();
    }

    private void showHelplineDialog() {
        new AlertDialog.Builder(this)
            .setTitle("📞 BB MART 24/7 Customer Care")
            .setMessage("Need help with your order, payment, or 7-day return?\n\n24/7 Helpline Number: " + HELPLINE_NUMBER + "\nOfficial UPI ID: " + STORE_UPI_ID)
            .setPositiveButton("📞 Call Now", (d, w) -> {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + HELPLINE_NUMBER)));
            })
            .setNeutralButton("💬 WhatsApp Chat", (d, w) -> {
                sendWhatsAppNotification("Hello BB MART Support, I need assistance with my order.");
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void renderProducts() {
        productContainer.removeAllViews();
        for (Product p : allProducts) {
            boolean matchCat = selectedCategory.equals("All") || p.category.equalsIgnoreCase(selectedCategory);
            boolean matchSearch = searchQuery.isEmpty() || p.name.toLowerCase().contains(searchQuery) || p.category.toLowerCase().contains(searchQuery);
            if (!matchCat || !matchSearch) continue;

            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(18);
            card.setCardElevation(4);
            card.setStrokeWidth(2);
            card.setStrokeColor(Color.parseColor("#FFE082"));
            card.setCardBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.setMargins(0, 0, 0, 18);
            card.setLayoutParams(cp);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(22, 22, 22, 22);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView icon = new TextView(this);
            icon.setText(p.emoji);
            icon.setTextSize(34);
            icon.setPadding(0, 0, 20, 0);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            TextView pName = new TextView(this);
            pName.setText(p.name);
            pName.setTextSize(15);
            pName.setTypeface(null, Typeface.BOLD);
            pName.setTextColor(Color.parseColor("#1A1A1A"));

            TextView pDesc = new TextView(this);
            pDesc.setText(p.category + " • " + p.desc);
            pDesc.setTextSize(12);
            pDesc.setTextColor(Color.DKGRAY);

            TextView pReturn = new TextView(this);
            pReturn.setText("🔄 7 Days Return  |  COD & UPI");
            pReturn.setTextSize(11);
            pReturn.setTextColor(Color.parseColor("#E65100"));

            TextView pPrice = new TextView(this);
            pPrice.setText("₹" + p.price + "  (MRP ₹" + p.mrp + ")");
            pPrice.setTextSize(14);
            pPrice.setTypeface(null, Typeface.BOLD);
            pPrice.setTextColor(Color.parseColor("#2E7D32"));

            info.addView(pName);
            info.addView(pDesc);
            info.addView(pReturn);
            info.addView(pPrice);

            Button addBtn = new Button(this);
            int qty = cart.getOrDefault(p, 0);
            addBtn.setText(qty == 0 ? "+ Add" : "Added (" + qty + ")");
            addBtn.setTypeface(null, Typeface.BOLD);
            addBtn.setBackgroundColor(qty == 0 ? Color.parseColor("#FFC107") : Color.parseColor("#1A1A1A"));
            addBtn.setTextColor(qty == 0 ? Color.parseColor("#1A1A1A") : Color.parseColor("#FFC107"));
            addBtn.setTextSize(12);
            addBtn.setOnClickListener(v -> {
                cart.put(p, cart.getOrDefault(p, 0) + 1);
                updateCartButton();
                renderProducts();
            });

            row.addView(icon);
            row.addView(info);
            row.addView(addBtn);
            card.addView(row);
            productContainer.addView(card);
        }
    }

    private void updateCartButton() {
        int count = 0, total = 0;
        for (Map.Entry<Product, Integer> e : cart.entrySet()) {
            count += e.getValue();
            total += e.getKey().price * e.getValue();
        }
        btnViewCart.setText("🛒 View Cart (" + count + " Items) - ₹" + total);
    }

    // 3. CHECKOUT & INVOICE GENERATION
    private void showCartDialog() {
        if (cart.isEmpty()) {
            Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 20);

        StringBuilder summary = new StringBuilder();
        StringBuilder picsBuilder = new StringBuilder();
        int total = 0;
        for (Map.Entry<Product, Integer> e : cart.entrySet()) {
            int sub = e.getKey().price * e.getValue();
            total += sub;
            picsBuilder.append(e.getKey().emoji).append(" ");
            summary.append(e.getKey().emoji).append(" ").append(e.getKey().name)
                   .append(" x").append(e.getValue()).append(" = ₹").append(sub).append("\n");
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
        final String orderPics = picsBuilder.toString().trim();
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
                String date = new SimpleDateFormat("dd MMM yy
