package com.biggboss.mart;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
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
import com.google.android.material.card.MaterialCardView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {

    // यहाँ अपना 10 अंकों का WhatsApp नंबर डालें (91 के साथ, जैसे 919876543210)
    private static final String STORE_WHATSAPP = "919999999999";
    // Admin Dashboard खोलने का गुप्त PIN (BB लोगो पर 5 बार टैप करने पर पूछेगा)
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
        policyNote.setText("✓ 100% Genuine Products   ✓ 7 Days Easy Return");
        policyNote.setGravity(Gravity.CENTER);
        policyNote.setTextColor(Color.parseColor("#3E2723"));
        policyNote.setTextSize(12);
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

        // Yellow Header Bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.parseColor("#FFC107"));
        header.setPadding(28, 28, 28, 24);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        // Secret Admin Trigger on BB Logo (Tap 5 times)
        TextView logoBadge = new TextView(this);
        logoBadge.setText("BB");
        logoBadge.setTextColor(Color.parseColor("#FFC107"));
        logoBadge.setTextSize(19);
        logoBadge.setTypeface(null, Typeface.BOLD);
        logoBadge.setPadding(20, 10, 20, 10);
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
        titleCol.setPadding(18, 0, 0, 0);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        TextView title = new TextView(this);
        title.setText("BB MART");
        title.setTextColor(Color.parseColor("#1A1A1A"));
        title.setTextSize(21);
        title.setTypeface(null, Typeface.BOLD);

        TextView userBar = new TextView(this);
        userBar.setText("Hi, " + custName + " (" + custPhone + ")");
        userBar.setTextColor(Color.parseColor("#3E2723"));
        userBar.setTextSize(12);
        userBar.setTypeface(null, Typeface.BOLD);

        titleCol.addView(title);
        titleCol.addView(userBar);

        Button btnOrders = new Button(this);
        btnOrders.setText("📦 Orders / Return");
        btnOrders.setTextSize(11);
        btnOrders.setAllCaps(false);
        btnOrders.setBackgroundColor(Color.parseColor("#1A1A1A"));
        btnOrders.setTextColor(Color.WHITE);
        btnOrders.setOnClickListener(v -> showCustomerOrdersDialog());

        topBar.addView(logoBadge);
        topBar.addView(titleCol);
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
        searchBox.setPadding(24, 18, 24, 18);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 18, 0, 0);
        searchBox.setLayoutParams(sp);

        TextView returnBanner = new TextView(this);
        returnBanner.setText("🛡️ 7 Days Easy Return Policy  |  🚚 Free Cash on Delivery");
        returnBanner.setTextColor(Color.parseColor("#1A1A1A"));
        returnBanner.setTextSize(11);
        returnBanner.setTypeface(null, Typeface.BOLD);
        returnBanner.setGravity(Gravity.CENTER);
        returnBanner.setPadding(0, 12, 0, 0);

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
            pReturn.setText("🔄 7 Days Return Available");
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

    private void showCartDialog() {
        if (cart.isEmpty()) {
            Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 20);

        StringBuilder summary = new StringBuilder();
        int total = 0;
        for (Map.Entry<Product, Integer> e : cart.entrySet()) {
            int sub = e.getKey().price * e.getValue();
            total += sub;
            summary.append("• ").append(e.getKey().name).append(" x").append(e.getValue()).append(" = ₹").append(sub).append("\n");
        }
        summary.append("\nTotal: ₹").append(total).append(" (7 Days Easy Return Included)");

        TextView tvSummary = new TextView(this);
        tvSummary.setText(summary.toString());
        box.addView(tvSummary);

        EditText etAddress = new EditText(this);
        etAddress.setHint("Enter Full Delivery Address & Pincode");
        etAddress.setText(prefs.getString("cust_addr", ""));
        box.addView(etAddress);

        final int finalTotal = total;
        new AlertDialog.Builder(this)
            .setTitle("🛒 Checkout - BB MART")
            .setView(box)
            .setPositiveButton("Place Order (COD)", (d, w) -> {
                String cAddr = etAddress.getText().toString().trim();
                if (cAddr.isEmpty()) {
                    Toast.makeText(this, "Please enter Delivery Address!", Toast.LENGTH_SHORT).show();
                    return;
                }
                prefs.edit().putString("cust_addr", cAddr).apply();
                String cName = prefs.getString("cust_name", "");
                String cPhone = prefs.getString("cust_phone", "");
                String orderId = "BB" + (System.currentTimeMillis() % 100000);
                String date = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());

                saveOrderRecord(orderId, date, cName, cPhone, cAddr, summary.toString(), finalTotal);
                sendWhatsAppNotification("*NEW ORDER #" + orderId + " - BB MART*\nCustomer: " + cName + " (" + cPhone + ")\nAddress: " + cAddr + "\n\n" + summary);
                cart.clear();
                updateCartButton();
                renderProducts();
            })
            .setNegativeButton("Clear Cart", (d, w) -> {
                cart.clear();
                updateCartButton();
                renderProducts();
            })
            .show();
    }

    private void showCustomerOrdersDialog() {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            if (orders.length() == 0) {
                new AlertDialog.Builder(this)
                    .setTitle("📦 My Orders & Return Policy")
                    .setMessage("No orders yet!\n\n🛡️ 7 Days Return Policy:\n• All products on BB MART are eligible for 7-day easy return/replacement from delivery date.\n• Keep original tag & packaging intact.")
                    .setPositiveButton("OK", null).show();
                return;
            }
            String[] orderLabels = new String[orders.length()];
            for (int i = 0; i < orders.length(); i++) {
                JSONObject o = orders.getJSONObject(i);
                orderLabels[i] = "Order #" + o.getString("id") + " (" + o.getString("date") + ") - ₹" + o.getInt("total") + " [" + o.getString("status") + "]";
            }
            new AlertDialog.Builder(this)
                .setTitle("📦 Select Order to Request 7-Day Return")
                .setItems(orderLabels, (d, idx) -> {
                    try {
                        JSONObject selected = orders.getJSONObject(idx);
                        String oId = selected.getString("id");
                        new AlertDialog.Builder(this)
                            .setTitle("🔄 7-Day Return Request")
                            .setMessage("Order #" + oId + "\n" + selected.getString("items") + "\n\nDo you want to submit a 7-Day Return Request for this order?")
                            .setPositiveButton("Request Return", (d2, w2) -> {
                                try {
                                    selected.put("status", "Return Requested");
                                    prefs.edit().putString("orders_json", orders.toString()).apply();
                                    sendWhatsAppNotification("*7-DAY RETURN REQUEST - BB MART*\nOrder ID: #" + oId + "\nCustomer: " + selected.getString("name") + " (" + selected.getString("phone") + ")\nItems:\n" + selected.getString("items"));
                                } catch (Exception ignored) {}
                            })
                            .setNegativeButton("Close", null).show();
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Logout Number", (d, w) -> {
                    prefs.edit().remove("cust_phone").apply();
                    showCustomerLoginScreen();
                })
                .setPositiveButton("Close", null).show();
        } catch (Exception e) {
            Toast.makeText(this, "Error loading orders", Toast.LENGTH_SHORT).show();
        }
    }

    private void promptAdminPin() {
        EditText etPin = new EditText(this);
        etPin.setHint("Enter Admin PIN (Default: 1234)");
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        new AlertDialog.Builder(this)
            .setTitle("🔐 BB MART Admin Login")
            .setView(etPin)
            .setPositiveButton("Open Dashboard", (d, w) -> {
                if (ADMIN_PIN.equals(etPin.getText().toString().trim())) {
                    showAdminDashboard();
                } else {
                    Toast.makeText(this, "Wrong Admin PIN!", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void showAdminDashboard() {
        String[] adminOptions = {
            "➕ Add New Product to Store",
            "🗑️ Manage / Delete Existing Products (" + allProducts.size() + ")",
            "📋 View All Customer Orders & Returns",
            "🔄 Reset Store to Default Catalog"
        };
        new AlertDialog.Builder(this)
            .setTitle("👑 BB MART Admin Dashboard")
            .setItems(adminOptions, (d, which) -> {
                if (which == 0) showAddProductDialog();
                else if (which == 1) showDeleteProductDialog();
                else if (which == 2) showAdminOrdersView();
                else if (which == 3) {
                    prefs.edit().remove("products_json").apply();
                    loadProductsFromStorage();
                    renderProducts();
                    Toast.makeText(this, "Catalog Reset to Default!", Toast.LENGTH_SHORT).show();
                }
            })
            .setPositiveButton("Close Dashboard", null).show();
    }

    private void showAddProductDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 20);

        EditText etName = new EditText(this); etName.setHint("Product Name (e.g. Men's Jacket)");
        EditText etCat = new EditText(this); etCat.setHint("Category (Men's Wear, Girls' Wear, Footwear, Sunglasses, Cosmetics, Bags, Lifestyle, Kitchen)");
        EditText etPrice = new EditText(this); etPrice.setHint("Selling Price (₹)"); etPrice.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText etMrp = new EditText(this); etMrp.setHint("MRP Price (₹)"); etMrp.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText etEmoji = new EditText(this); etEmoji.setHint("Icon Emoji (e.g. 🧥, 👟, 💄, 👜)");
        EditText etDesc = new EditText(this); etDesc.setHint("Short Description / Size");

        box.addView(etName); box.addView(etCat); box.addView(etPrice);
        box.addView(etMrp); box.addView(etEmoji); box.addView(etDesc);

        new AlertDialog.Builder(this)
            .setTitle("➕ Add New Product")
            .setView(box)
            .setPositiveButton("Publish Product", (d, w) -> {
                try {
                    String name = etName.getText().toString().trim();
                    String cat = etCat.getText().toString().trim();
                    int price = Integer.parseInt(etPrice.getText().toString().trim());
                    int mrp = Integer.parseInt(etMrp.getText().toString().trim());
                    String emoji = etEmoji.getText().toString().trim().isEmpty() ? "🛍️" : etEmoji.getText().toString().trim();
                    String desc = etDesc.getText().toString().trim();

                    allProducts.add(0, new Product("P" + System.currentTimeMillis(), name, cat, price, mrp, emoji, desc));
                    saveProductsToStorage();
                    renderProducts();
                    Toast.makeText(this, "Product Added Live!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Please fill all fields properly!", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void showDeleteProductDialog() {
        String[] names = new String[allProducts.size()];
        for (int i = 0; i < allProducts.size(); i++) {
            names[i] = allProducts.get(i).emoji + " " + allProducts.get(i).name + " (₹" + allProducts.get(i).price + ")";
        }
        new AlertDialog.Builder(this)
            .setTitle("🗑️ Tap Product to Remove")
            .setItems(names, (d, idx) -> {
                allProducts.remove(idx);
                saveProductsToStorage();
                renderProducts();
                Toast.makeText(this, "Product Removed!", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Back", null).show();
    }

    private void showAdminOrdersView() {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < orders.length(); i++) {
                JSONObject o = orders.getJSONObject(i);
                sb.append("Order #").append(o.getString("id")).append(" [").append(o.getString("status")).append("]\n")
                  .append("Customer: ").append(o.getString("name")).append(" (").append(o.getString("phone")).append(")\n")
                  .append("Address: ").append(o.getString("addr")).append("\n")
                  .append(o.getString("items")).append("\n------------------\n");
            }
            new AlertDialog.Builder(this)
                .setTitle("📋 All Store Orders (" + orders.length() + ")")
                .setMessage(sb.length() == 0 ? "No orders placed yet." : sb.toString())
                .setPositiveButton("OK", null).show();
        } catch (Exception ignored) {}
    }

    private void saveOrderRecord(String id, String date, String name, String phone, String addr, String items, int total) {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            JSONObject obj = new JSONObject();
            obj.put("id", id); obj.put("date", date); obj.put("name", name);
            obj.put("phone", phone); obj.put("addr", addr); obj.put("items", items);
            obj.put("total", total); obj.put("status", "Confirmed");
            orders.put(obj);
            prefs.edit().putString("orders_json", orders.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void saveProductsToStorage() {
        try {
            JSONArray arr = new JSONArray();
            for (Product p : allProducts) {
                JSONObject o = new JSONObject();
                o.put("id", p.id); o.put("name", p.name); o.put("cat", p.category);
                o.put("price", p.price); o.put("mrp", p.mrp); o.put("emoji", p.emoji); o.put("desc", p.desc);
                arr.put(o);
            }
            prefs.edit().putString("products_json", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void loadProductsFromStorage() {
        allProducts.clear();
        if (prefs.contains("products_json")) {
            try {
                JSONArray arr = new JSONArray(prefs.getString("products_json", "[]"));
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    allProducts.add(new Product(o.getString("id"), o.getString("name"), o.getString("cat"),
                            o.getInt("price"), o.getInt("mrp"), o.getString("emoji"), o.getString("desc")));
                }
                return;
            } catch (Exception ignored) {}
        }
        allProducts.add(new Product("1", "Men's Slim Fit Casual Shirt", "Men's Wear", 499, 999, "👔", "100% Cotton | Sizes: M, L, XL"));
        allProducts.add(new Product("2", "Men's Stretchable Denim Jeans", "Men's Wear", 799, 1499, "👖", "Dark Blue | Comfort Fit"));
        allProducts.add(new Product("3", "Girls' Floral Printed Kurti Set", "Girls' Wear", 649, 1299, "👗", "Rayon Fabric with Dupatta"));
        allProducts.add(new Product("4", "Women's Stylish Western Top", "Girls' Wear", 399, 799, "👚", "Party & Casual Wear"));
        allProducts.add(new Product("5", "Men's Running Sports Shoes", "Footwear", 699, 1399, "👟", "Lightweight Air Cushion Sole"));
        allProducts.add(new Product("6", "Soft Ortho Daily Slippers", "Footwear", 249, 499, "🩴", "Anti-Skid Comfort Flip-Flops"));
        allProducts.add(new Product("7", "UV400 Polarized Aviator Sunglasses", "Sunglasses", 299, 799, "🕶️", "Unisex Metal Frame with Case"));
        allProducts.add(new Product("8", "Matte Lipstick Combo (Set of 4)", "Cosmetics", 349, 699, "💄", "Long Lasting Waterproof Shades"));
        allProducts.add(new Product("9", "Vitamin C Glow Face Serum", "Cosmetics", 299, 549, "🧴", "30ml | For All Skin Types"));
        allProducts.add(new Product("10", "Women's Designer Handbag", "Bags", 599, 1299, "👜", "PU Leather | 3 Spacious Pockets"));
        allProducts.add(new Product("11", "Waterproof Laptop Backpack (30L)", "Bags", 649, 1399, "🎒", "College & Office Travel Bag"));
        allProducts.add(new Product("12", "Smart LED Digital Watch", "Lifestyle", 399, 999, "⌚", "Silicone Strap | Water Resistant"));
        allProducts.add(new Product("13", "Non-Stick Cookware Set (3 Pcs)", "Kitchen", 899, 1799, "🍳", "Fry Pan, Tawa & Kadhai"));
        allProducts.add(new Product("14", "Vegetable Chopper & Cutter (900ml)", "Kitchen", 229, 499, "🥗", "6 Sharp Stainless Blades"));
        saveProductsToStorage();
    }

    private void sendWhatsAppNotification(String msg) {
        try {
            String url = "https://whatsapp.com" + STORE_WHATSAPP + "&text=" + URLEncoder.encode(msg, "UTF-8");
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Action Completed Successfully!", Toast.LENGTH_LONG).show();
        }
    }
}
Help Line Number 9278189704
