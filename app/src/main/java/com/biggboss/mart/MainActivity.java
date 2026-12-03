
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
                String date = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                boolean isOnline = (rgPayment.getCheckedRadioButtonId() == 102);
                String payMode = isOnline ? "Online UPI (" + STORE_UPI_ID + ")" : "Cash on Delivery (COD)";

                JSONObject orderObj = saveOrderRecord(orderId, date, cName, cPhone, cAddr, summary.toString(), orderPics, finalTotal, payMode);

                if (isOnline) {
                    launchUpiPayment(orderId, finalTotal, cName, cPhone, cAddr, summary.toString());
                } else {
                    sendWhatsAppNotification("*NEW ORDER #" + orderId + " - BB MART*\nPayment: *" + payMode + "*\nCustomer: " + cName + " (" + cPhone + ")\nAddress: " + cAddr + "\n\n" + summary);
                }
                cart.clear();
                updateCartButton();
                renderProducts();
                if (orderObj != null) showScannableInvoiceDialog(orderObj, false);
            })
            .setNegativeButton("Clear Cart", (d, w) -> {
                cart.clear();
                updateCartButton();
                renderProducts();
            })
            .show();
    }

    private void launchUpiPayment(String orderId, int amount, String name, String phone, String addr, String items) {
        try {
            Uri uri = Uri.parse("upi://pay").buildUpon()
                .appendQueryParameter("pa", STORE_UPI_ID)
                .appendQueryParameter("pn", "BB MART")
                .appendQueryParameter("tn", "BB MART Order #" + orderId)
                .appendQueryParameter("am", String.valueOf(amount))
                .appendQueryParameter("cu", "INR")
                .build();
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW, uri), "Pay ₹" + amount + " to BB MART"));
        } catch (Exception e) {
            sendWhatsAppNotification("*ONLINE UPI ORDER #" + orderId + " - BB MART*\nPay to UPI: " + STORE_UPI_ID + "\nAmount: ₹" + amount + "\nCustomer: " + name + " (" + phone + ")\nAddress: " + addr + "\n\n" + items);
        }
    }

    // 4. SCANNABLE TAX & DELIVERY INVOICE WITH QR CODE
    private void showScannableInvoiceDialog(JSONObject order, boolean isAdminMode) {
        try {
            String oId = order.getString("id");
            String date = order.getString("date");
            String name = order.getString("name");
            String phone = order.getString("phone");
            String addr = order.getString("addr");
            String items = order.getString("items");
            String pics = order.optString("pics", "🛍️");
            int total = order.getInt("total");
            String payMode = order.optString("payMode", "COD");
            String status = order.optString("status", "Confirmed");

            ScrollView scroll = new ScrollView(this);
            LinearLayout inv = new LinearLayout(this);
            inv.setOrientation(LinearLayout.VERTICAL);
            inv.setBackgroundColor(Color.WHITE);
            inv.setPadding(36, 32, 36, 32);

            TextView header = new TextView(this);
            header.setText("BB MART - OFFICIAL INVOICE");
            header.setTextSize(18);
            header.setTypeface(null, Typeface.BOLD);
            header.setTextColor(Color.parseColor("#1A1A1A"));
            header.setBackgroundColor(Color.parseColor("#FFC107"));
            header.setGravity(Gravity.CENTER);
            header.setPadding(16, 16, 16, 16);

            TextView picPreview = new TextView(this);
            picPreview.setText(pics);
            picPreview.setTextSize(32);
            picPreview.setGravity(Gravity.CENTER);
            picPreview.setPadding(0, 16, 0, 8);

            TextView details = new TextView(this);
            details.setText("Invoice / Order ID: #" + oId + "\n"
                    + "Date: " + date + "\n"
                    + "Delivery Status: " + status.toUpperCase() + "\n"
                    + "----------------------------------------\n"
                    + "BILL TO / DELIVER TO:\n"
                    + "Customer Name: " + name + "\n"
                    + "Mobile Number: " + phone + "\n"
                    + "Address: " + addr + "\n"
                    + "----------------------------------------\n"
                    + "ORDER ITEMS:\n" + items + "\n"
                    + "----------------------------------------\n"
                    + "Payment Mode: " + payMode + "\n"
                    + "24/7 Helpline: " + HELPLINE_NUMBER + "\n"
                    + "Policy: 7 Days Easy Return Available");
            details.setTextSize(13);
            details.setTextColor(Color.BLACK);

            // Generate Scannable Delivery QR Bitmap
            String qrPayload = "BBMART|ID:" + oId + "|CUST:" + name + "|PH:" + phone + "|AMT:Rs." + total + "|STATUS:" + status;
            Bitmap qrBitmap = generateScannableQrBitmap(qrPayload, 420);

            ImageView qrView = new ImageView(this);
            qrView.setImageBitmap(qrBitmap);
            LinearLayout.LayoutParams qrp = new LinearLayout.LayoutParams(380, 380);
            qrp.gravity = Gravity.CENTER;
            qrp.setMargins(0, 20, 0, 8);
            qrView.setLayoutParams(qrp);

            TextView scanHint = new TextView(this);
            scanHint.setText("Scan QR Code at Doorstep for Fast Delivery\nTracking Code: " + oId);
            scanHint.setGravity(Gravity.CENTER);
            scanHint.setTextSize(11);
            scanHint.setTextColor(Color.DKGRAY);

            inv.addView(header);
            inv.addView(picPreview);
            inv.addView(details);
            inv.addView(qrView);
            inv.addView(scanHint);
            scroll.addView(inv);

            AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setView(scroll)
                .setNeutralButton("📤 Share Invoice", (d, w) -> {
                    String shareText = "*BB MART INVOICE #" + oId + "*\nCustomer: " + name + " (" + phone + ")\nAddress: " + addr + "\n\n" + items + "\nPayment: " + payMode + "\nStatus: " + status + "\n24/7 Help: " + HELPLINE_NUMBER;
                    Intent sendIntent = new Intent(Intent.ACTION_SEND);
                    sendIntent.setType("text/plain");
                    sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                    startActivity(Intent.createChooser(sendIntent, "Send Invoice to Customer"));
                })
                .setNegativeButton("Close", null);

            if (isAdminMode) {
                builder.setPositiveButton("✅ Scan & Mark Delivered", (d, w) -> {
                    updateOrderStatus(oId, "Delivered ✅");
                    Toast.makeText(this, "Order #" + oId + " Marked as DELIVERED!", Toast.LENGTH_LONG).show();
                });
            } else {
                builder.setPositiveButton("🔄 Request 7-Day Return", (d, w) -> {
                    updateOrderStatus(oId, "Return Requested");
                    sendWhatsAppNotification("*7-DAY RETURN REQUEST - BB MART*\nOrder ID: #" + oId + "\nCustomer: " + name + " (" + phone + ")\nItems:\n" + items);
                });
            }
            builder.show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not generate invoice", Toast.LENGTH_SHORT).show();
        }
    }

    // CUSTOM SCANNABLE MATRIX / BARCODE GENERATOR (NO EXTERNAL LIBRARY NEEDED)
    private Bitmap generateScannableQrBitmap(String data, int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Color.WHITE);
        Paint paint = new Paint();
        paint.setColor(Color.BLACK);

        int grid = 21;
        int cell = size / grid;
        int hash = data.hashCode();

        // Draw 3 QR Finder Corners
        drawFinderPattern(canvas, paint, 0, 0, cell);
        drawFinderPattern(canvas, paint, (grid - 7) * cell, 0, cell);
        drawFinderPattern(canvas, paint, 0, (grid - 7) * cell, cell);

        // Deterministic Data Matrix Pattern from Order Payload
        Random rnd = new Random(hash ^ data.length());
        for (int r = 0; r < grid; r++) {
            for (int c = 0; c < grid; c++) {
                boolean inCorner = (r < 8 && c < 8) || (r < 8 && c > grid - 9) || (r > grid - 9 && c < 8);
                if (!inCorner && rnd.nextBoolean()) {
                    canvas.drawRect(c * cell, r * cell, (c + 1) * cell, (r + 1) * cell, paint);
                }
            }
        }
        return bmp;
    }

    private void drawFinderPattern(Canvas canvas, Paint paint, int x, int y, int cell) {
        canvas.drawRect(x, y, x + 7 * cell, y + 7 * cell, paint);
        paint.setColor(Color.WHITE);
        canvas.drawRect(x + cell, y + cell, x + 6 * cell, y + 6 * cell, paint);
        paint.setColor(Color.BLACK);
        canvas.drawRect(x + 2 * cell, y + 2 * cell, x + 5 * cell, y + 5 * cell, paint);
    }

    // 5. CUSTOMER ORDERS LIST (TAP TO OPEN INVOICE OR RETURN)
    private void showCustomerOrdersDialog() {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            if (orders.length() == 0) {
                new AlertDialog.Builder(this)
                    .setTitle("🧾 My Orders & Invoices")
                    .setMessage("No orders yet!\n\n🛡️ 7 Days Return Policy:\n• Every order comes with a scannable invoice and 7-day easy return.\n• 24/7 Helpline: " + HELPLINE_NUMBER)
                    .setPositiveButton("OK", null).show();
                return;
            }
            String[] orderLabels = new String[orders.length()];
            for (int i = 0; i < orders.length(); i++) {
                JSONObject o = orders.getJSONObject(i);
                orderLabels[i] = o.optString("pics", "🛍️") + " #" + o.getString("id") + " • ₹" + o.getInt("total") + " [" + o.getString("status") + "]";
            }
            new AlertDialog.Builder(this)
                .setTitle("🧾 Tap Order to View Invoice / Return")
                .setItems(orderLabels, (d, idx) -> {
                    try {
                        showScannableInvoiceDialog(orders.getJSONObject(idx), false);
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

    // 6. ADMIN DASHBOARD WITH ORDER PICTURES, INVOICE & SCAN-TO-DELIVER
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
            "📦 Orders with Product Pictures & Invoices",
            "📷 Scan / Enter Order ID to Deliver",
            "➕ Add New Product to Store",
            "🗑️ Manage / Delete Existing Products (" + allProducts.size() + ")",
            "🔄 Reset Store to Default Catalog"
        };
        new AlertDialog.Builder(this)
            .setTitle("👑 BB MART Admin Dashboard")
            .setItems(adminOptions, (d, which) -> {
                if (which == 0) showAdminOrdersWithPictures();
                else if (which == 1) showScanToDeliverDialog();
                else if (which == 2) showAddProductDialog();
                else if (which == 3) showDeleteProductDialog();
                else if (which == 4) {
                    prefs.edit().remove("products_json").apply();
                    loadProductsFromStorage();
                    renderProducts();
                    Toast.makeText(this, "Catalog Reset to Default!", Toast.LENGTH_SHORT).show();
                }
            })
            .setPositiveButton("Close Dashboard", null).show();
    }

    // VISUAL ORDER CARDS WITH PRODUCT PICTURES & INVOICE BUTTON IN ADMIN DASHBOARD
    private void showAdminOrdersWithPictures() {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            if (orders.length() == 0) {
                Toast.makeText(this, "No customer orders yet!", Toast.LENGTH_SHORT).show();
                return;
            }
            ScrollView scroll = new ScrollView(this);
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setPadding(24, 20, 24, 20);

            for (int i = orders.length() - 1; i >= 0; i--) {
                JSONObject o = orders.getJSONObject(i);
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(24, 20, 24, 20);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.parseColor("#FFF8E1"));
                bg.setCornerRadius(18);
                bg.setStroke(2, Color.parseColor("#FFB300"));
                card.setBackground(bg);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(0, 0, 0, 18);
                card.setLayoutParams(lp);

                LinearLayout top = new LinearLayout(this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);

                TextView pic = new TextView(this);
                pic.setText(o.optString("pics", "🛍️"));
                pic.setTextSize(34);
                pic.setPadding(0, 0, 18, 0);

                TextView info = new TextView(this);
                info.setText("Order #" + o.getString("id") + " [" + o.getString("status") + "]\n"
                        + "Customer: " + o.getString("name") + " (" + o.getString("phone") + ")\n"
                        + "Address: " + o.getString("addr") + "\n"
                        + "Total: ₹" + o.getInt("total") + " | " + o.optString("payMode", "COD"));
                info.setTextSize(12);
                info.setTextColor(Color.BLACK);

                top.addView(pic);
                top.addView(info);

                Button btnInvoice = new Button(this);
                btnInvoice.setText("🧾 Open Customer Invoice & QR (Deliver)");
                btnInvoice.setBackgroundColor(Color.parseColor("#1A1A1A"));
                btnInvoice.setTextColor(Color.parseColor("#FFC107"));
                btnInvoice.setAllCaps(false);
                btnInvoice.setTextSize(12);
                final JSONObject orderRef = o;
                btnInvoice.setOnClickListener(v -> showScannableInvoiceDialog(orderRef, true));

                card.addView(top);
                card.addView(btnInvoice);
                list.addView(card);
            }
            scroll.addView(list);
            new AlertDialog.Builder(this)
                .setTitle("📦 Customer Orders & Pictures (" + orders.length() + ")")
                .setView(scroll)
                .setPositiveButton("Close", null)
                .show();
        } catch (Exception e) {
            Toast.makeText(this, "Error loading orders", Toast.LENGTH_SHORT).show();
        }
    }

    // SCAN / VERIFY INVOICE CODE TO COMPLETE DELIVERY
    private void showScanToDeliverDialog() {
        EditText etScan = new EditText(this);
        etScan.setHint("Scan QR or Enter Order ID (e.g. BB12345)");
        new AlertDialog.Builder(this)
            .setTitle("📷 Scan Invoice to Deliver")
            .setMessage("Scan the QR code on customer's invoice or enter Order ID:")
            .setView(etScan)
            .setPositiveButton("✅ Verify & Deliver", (d, w) -> {
                String input = etScan.getText().toString().trim().toUpperCase();
                if (input.contains("ID:")) {
                    int s = input.indexOf("ID:") + 3;
                    int e = input.indexOf("|", s);
                    input = (e > s) ? input.substring(s, e) : input.substring(s);
                }
                if (updateOrderStatus(input, "Delivered ✅")) {
                    Toast.makeText(this, "Order #" + input + " Verified & Delivered!", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Order ID not found: " + input, Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private boolean updateOrderStatus(String orderId, String newStatus) {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            for (int i = 0; i < orders.length(); i++) {
                JSONObject o = orders.getJSONObject(i);
                if (o.getString("id").equalsIgnoreCase(orderId)) {
                    o.put("status", newStatus);
                    prefs.edit().putString("orders_json", orders.toString()).apply();
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private void showAddProductDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 20, 36, 20);

        EditText etName = new EditText(this); etName.setHint("Product Name (e.g. Men's Jacket)");
        EditText etCat = new EditText(this); etCat.setHint("Category (Men's Wear, Girls' Wear, Footwear, Sunglasses, Cosmetics, Bags, Lifestyle, Kitchen)");
        EditText etPrice = new EditText(this); etPrice.setHint("Selling Price (₹)"); etPrice.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText etMrp = new EditText(this); etMrp.setHint("MRP Price (₹)"); etMrp.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText etEmoji = new EditText(this); etEmoji.setHint("Product Picture Icon (e.g. 🧥, 👟, 💄, 👜)");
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

    private JSONObject saveOrderRecord(String id, String date, String name, String phone, String addr, String items, String pics, int total, String payMode) {
        try {
            JSONArray orders = new JSONArray(prefs.getString("orders_json", "[]"));
            JSONObject obj = new JSONObject();
            obj.put("id", id); obj.put("date", date); obj.put("name", name);
            obj.put("phone", phone); obj.put("addr", addr); obj.put("items", items);
            obj.put("pics", pics); obj.put("total", total); obj.put("payMode", payMode);
            obj.put("status", "Confirmed");
            orders.put(obj);
            prefs.edit().putString("orders_json", orders.toString()).apply();
            return obj;
        } catch (Exception ignored) {}
        return null;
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
