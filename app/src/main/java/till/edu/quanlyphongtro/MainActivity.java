package till.edu.quanlyphongtro;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.Menu;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends AppCompatActivity {
    private static final int TAB_HOME = 1;
    private static final int TAB_ROOMS = 2;
    private static final int TAB_TENANTS = 3;
    private static final int TAB_INVOICES = 4;
    private EditText electricPrice, waterPrice, trashFee, internetFee, collectionDay, contractNoticeDays, residenceNoticeDays;
    private LinearLayout content;
    private BottomNavigationView bottomNavigation;
    private TroDatabase database;
    private ActivityResultLauncher<String> createBackupLauncher;
    private ActivityResultLauncher<String[]> restoreBackupLauncher;
    private String roomFilter = "Tất cả";
    private String roomSearch = "";
    private String tenantStatusFilter = "Đang ở";
    private String invoiceRoomFilter = "Tất cả";
    private int invoiceFilterMonth = 0;
    private int invoiceFilterYear = 0;
    private boolean invoiceAllMonths = false;
    private String invoiceStatusFilter = "Tất cả";
    private android.widget.FrameLayout contentContainer;
    private ScrollView mainScroll;
    private int activeTab = TAB_HOME;
    private Button invoiceFab;
    private java.util.HashSet<Long> tenantFilterIds;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/octet-stream"),
                this::exportBackup);
        restoreBackupLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(), this::confirmRestore);
        WindowCompat.enableEdgeToEdge(getWindow());
        database = new TroDatabase(this);
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            database.seedReportSample();
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF0F6FB);
        setContentView(root);
        androidx.core.view.WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), root);
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(0xFF008F83);
        Button menuButton = new Button(this);
        menuButton.setText("☰");
        menuButton.setTextSize(24);
        menuButton.setTextColor(0xFFFFFFFF);
        menuButton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        menuButton.setContentDescription("Mở menu");
        toolbar.addView(menuButton, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView toolbarTitle = new TextView(this);
        toolbarTitle.setText("Quản lý nhà trọ");
        toolbarTitle.setTextSize(22);
        toolbarTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        toolbarTitle.setTextColor(0xFFFFFFFF);
        toolbar.addView(toolbarTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        android.view.View homeIcon = new android.view.View(this) {
            private final android.graphics.Paint paint =
                    new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                float unit = dp(48);
                float scale = unit / 48f;
                canvas.save();
                canvas.translate((getWidth() - unit) / 2f, (getHeight() - unit) / 2f);
                canvas.scale(scale, scale);

                paint.setColor(0xFFFFFFFF);
                paint.setStyle(android.graphics.Paint.Style.STROKE);
                paint.setStrokeWidth(4.2f);
                paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);

                android.graphics.Path roof = new android.graphics.Path();
                roof.moveTo(6, 22);
                roof.quadTo(24, 5, 42, 22);
                canvas.drawPath(roof, paint);

                android.graphics.Path walls = new android.graphics.Path();
                walls.moveTo(11, 21);
                walls.lineTo(11, 37);
                walls.moveTo(37, 21);
                walls.lineTo(37, 37);
                canvas.drawPath(walls, paint);

                paint.setStyle(android.graphics.Paint.Style.FILL);
                canvas.drawRoundRect(32, 8, 39, 18, 1.5f, 1.5f, paint);
                canvas.drawRoundRect(19, 23, 24, 28, 1, 1, paint);
                canvas.drawRoundRect(27, 23, 32, 28, 1, 1, paint);
                canvas.drawRoundRect(19, 30, 24, 35, 1, 1, paint);
                canvas.drawRoundRect(27, 30, 32, 35, 1, 1, paint);

                paint.setColor(0xFF75E59A);
                android.graphics.Path leaf = new android.graphics.Path();
                leaf.moveTo(11, 37);
                leaf.cubicTo(8, 29, 3, 27, 1, 28);
                leaf.cubicTo(3, 34, 6, 37, 11, 37);
                canvas.drawPath(leaf, paint);

                paint.setColor(0xFFFFFFFF);
                paint.setStyle(android.graphics.Paint.Style.STROKE);
                paint.setStrokeWidth(3.1f);
                android.graphics.Path sweep = new android.graphics.Path();
                sweep.moveTo(3, 39);
                sweep.cubicTo(16, 45, 28, 34, 44, 36);
                canvas.drawPath(sweep, paint);
                canvas.restore();
            }
        };
        homeIcon.setContentDescription("Trang chủ");
        homeIcon.setOnClickListener(v -> showHome());
        toolbar.addView(homeIcon, new LinearLayout.LayoutParams(dp(56), dp(56)));
        root.addView(toolbar);
        menuButton.setOnClickListener(v -> showNavigationMenu(menuButton));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(12));
        mainScroll = new ScrollView(this);
        mainScroll.setFillViewport(true);
        mainScroll.addView(content);

        contentContainer = new android.widget.FrameLayout(this);
        contentContainer.addView(mainScroll, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        invoiceFab = new Button(this);
        invoiceFab.setText("+  Lập hóa đơn");
        invoiceFab.setAllCaps(false);
        invoiceFab.setTextSize(15);
        invoiceFab.setTypeface(null, android.graphics.Typeface.BOLD);
        invoiceFab.setTextColor(0xFFFFFFFF);
        invoiceFab.setPadding(dp(22), dp(12), dp(24), dp(12));
        invoiceFab.setMinHeight(dp(50));
        invoiceFab.setMinimumHeight(dp(50));
        android.graphics.drawable.GradientDrawable fabBg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFFFF9800, 0xFFEF6C00});
        fabBg.setCornerRadius(dp(26));
        invoiceFab.setBackground(fabBg);
        invoiceFab.setElevation(dp(7));
        invoiceFab.setVisibility(android.view.View.GONE);
        invoiceFab.setOnClickListener(v -> showCreateInvoice());
        android.widget.FrameLayout.LayoutParams fabParams = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        fabParams.setMargins(0, 0, dp(16), dp(14));
        contentContainer.addView(invoiceFab, fabParams);

        root.addView(contentContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        bottomNavigation = new BottomNavigationView(this);
        bottomNavigation.getMenu().add(Menu.NONE, TAB_HOME, Menu.NONE, "Trang chủ")
                .setIcon(android.R.drawable.ic_menu_view);
        bottomNavigation.getMenu().add(Menu.NONE, TAB_ROOMS, Menu.NONE, "Phòng")
                .setIcon(android.R.drawable.ic_menu_agenda);
        bottomNavigation.getMenu().add(Menu.NONE, TAB_TENANTS, Menu.NONE, "Người thuê")
                .setIcon(android.R.drawable.ic_menu_myplaces);
        bottomNavigation.getMenu().add(Menu.NONE, TAB_INVOICES, Menu.NONE, "Hóa đơn")
                .setIcon(android.R.drawable.ic_menu_manage);
        bottomNavigation.setLabelVisibilityMode(BottomNavigationView.LABEL_VISIBILITY_LABELED);
        bottomNavigation.setBackgroundColor(0xFFFFFFFF);
        bottomNavigation.setElevation(dp(8));
        android.content.res.ColorStateList navigationColors = new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{0xFF078F83, 0xFF7B8797});
        bottomNavigation.setItemIconTintList(navigationColors);
        bottomNavigation.setItemTextColor(navigationColors);
        bottomNavigation.setItemActiveIndicatorColor(
                android.content.res.ColorStateList.valueOf(0xFFC8ECE6));
        bottomNavigation.getMenu().findItem(TAB_HOME).setChecked(true);
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == TAB_HOME) showHome();
            else if (item.getItemId() == TAB_ROOMS) showRooms();
            else if (item.getItemId() == TAB_TENANTS) showTenants();
            else if (item.getItemId() == TAB_INVOICES) showInvoices();
            else return false;
            return true;
        });
        root.addView(bottomNavigation, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        showHome();
        ReminderScheduler.schedule(this);
        if (getIntent().getBooleanExtra("open_reminders", false)) showReminders();
    }

    private void showNavigationMenu(android.view.View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Thống kê").setOnMenuItemClickListener(item -> { showStatistics(); return true; });
        menu.getMenu().add("Nhắc việc").setOnMenuItemClickListener(item -> { showReminders(); return true; });
        menu.getMenu().add("Giá dịch vụ").setOnMenuItemClickListener(item -> { showSettings(); return true; });
        menu.getMenu().add("Sao lưu / Khôi phục").setOnMenuItemClickListener(item -> { showDataTools(); return true; });
        menu.show();
    }

    private void showHome() {
        content.removeAllViews();
        selectBottomTab(TAB_HOME);
        addTitle("▦   Tổng quan");
        java.util.Calendar now = java.util.Calendar.getInstance();
        TextView monthLabel = new TextView(this);
        monthLabel.setText("Tháng " + (now.get(java.util.Calendar.MONTH) + 1)
                + "/" + now.get(java.util.Calendar.YEAR));
        monthLabel.setTextSize(16);
        monthLabel.setTypeface(null, android.graphics.Typeface.NORMAL);
        monthLabel.setTextColor(0xFF59677D);
        monthLabel.setGravity(Gravity.CENTER);
        content.addView(monthLabel);
        Cursor summary = database.summary(now.get(java.util.Calendar.MONTH) + 1,
                now.get(java.util.Calendar.YEAR));
        if (summary.moveToFirst()) {
            addDashboardGrid(summary.getInt(0), summary.getInt(1), summary.getLong(3), summary.getLong(2));
        }
        summary.close();
        addHomeAlert();
        addSectionHeading("Thao tác nhanh");
        addDashboardGridButton("Lập hóa đơn", "Nhập chỉ số điện nước", this::showCreateInvoice,
                "Thêm người thuê", "Tạo hồ sơ và hợp đồng", this::showAddTenant);
        addSectionHeading("Hóa đơn gần đây");
        addRecentInvoices();
    }

    private void addDashboardGrid(int roomCount, int vacantCount, long unpaid, long revenue) {
        addMetricRow("Tổng số phòng", String.valueOf(roomCount),
                "Phòng trống", String.valueOf(vacantCount));
        addMetricRow("Chưa thu", formatMoney(unpaid),
                "Đã thu tháng này", formatMoney(revenue));
    }

    private void addMetricRow(String leftTitle, String leftValue, String rightTitle, String rightValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addMetricCell(row, leftTitle, leftValue);
        addMetricCell(row, rightTitle, rightValue);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        content.addView(row, params);
    }

    private void addMetricCell(LinearLayout row, String title, String value) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(0xFFFFFFFF);
        background.setCornerRadius(dp(22));
        card.setElevation(dp(3));
        card.setBackground(background);
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(14);
        label.setTypeface(null, android.graphics.Typeface.NORMAL);
        label.setTextColor(0xFF59677D);
        TextView amount = new TextView(this);
        amount.setText(value);
        amount.setTextSize(22);
        amount.setTypeface(null, android.graphics.Typeface.BOLD);
        amount.setTextColor(title.contains("Chưa thu") ? 0xFFE65100
                : title.contains("Phòng trống") ? 0xFF0759C7
                : title.contains("Đã thu") ? 0xFF009875 : 0xFF20283A);
        LinearLayout.LayoutParams amountParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        amountParams.topMargin = dp(4);
        card.addView(label);
        card.addView(amount, amountParams);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                0, dp(104), 1);
        cardParams.setMargins(dp(4), 0, dp(4), 0);
        row.addView(card, cardParams);
    }

    private void addHomeAlert() {
        Cursor settings = database.settings();
        int contractDays = settings.moveToFirst() ? settings.getInt(5) : 10;
        int residenceDays = settings.moveToFirst() ? settings.getInt(6) : 7;
        settings.close();
        Cursor counts = database.tenantAlertCounts(contractDays, residenceDays);
        int expiring = 0;
        int unregistered = 0;
        if (counts.moveToFirst()) {
            expiring = counts.isNull(0) ? 0 : counts.getInt(0);
            unregistered = counts.isNull(1) ? 0 : counts.getInt(1);
        }
        counts.close();
        if (expiring + unregistered == 0) return;

        Button alert = new Button(this);
        alert.setAllCaps(false);
        alert.setTextColor(0xFFB94A00);
        alert.setTextSize(15);
        alert.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        alert.setPadding(dp(16), dp(8), dp(16), dp(8));
        android.graphics.drawable.GradientDrawable alertBackground = new android.graphics.drawable.GradientDrawable();
        alertBackground.setColor(0xFFFFF1D5);
        alertBackground.setCornerRadius(dp(22));
        alertBackground.setStroke(dp(1), 0xFFFFD38B);
        alert.setBackground(alertBackground);
        alert.setText("⚠   " + expiring + " hợp đồng sắp hết hạn\n     "
                + unregistered + " người chưa đăng ký cư trú     ›");
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(14);
        content.addView(alert, params);
        alert.setOnClickListener(v -> {
            tenantFilterIds = new java.util.HashSet<>();
            Cursor matches = database.tenantsNeedingAttention(contractDays, residenceDays);
            while (matches.moveToNext()) tenantFilterIds.add(matches.getLong(0));
            matches.close();
            showTenants();
        });
    }

    private void addSectionHeading(String title) {
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(20);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setTextColor(0xFF08766F);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(4), dp(22), 0, dp(8));
        content.addView(heading, params);
    }

    private void addRecentInvoices() {
        Cursor invoices = database.invoices();
        int shown = 0;
        while (invoices.moveToNext() && shown < 3) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
            background.setColor(0xFFFFFFFF);
            background.setCornerRadius(dp(12));
            card.setBackground(background);
            card.setElevation(dp(3));
            TextView room = new TextView(this);
            room.setText(invoices.getString(1) + " · " + invoices.getInt(2) + "/" + invoices.getInt(3));
            room.setTextSize(15);
            room.setTypeface(null, android.graphics.Typeface.BOLD);
            room.setTextColor(0xFF212121);
            TextView status = new TextView(this);
            status.setText((invoices.getInt(7) == 1 ? "Đã thu" : "Chưa thu")
                    + "  ·  " + formatMoney(invoices.getLong(6)));
            status.setTextSize(14);
            status.setTextColor(invoices.getInt(7) == 1 ? 0xFF2E7D32 : 0xFFE65100);
            card.addView(room);
            card.addView(status);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(6);
            content.addView(card, params);
            card.setOnClickListener(v -> showInvoices());
            shown++;
        }
        invoices.close();
        if (shown == 0) addMessage("Chưa có hóa đơn. Nhấn “Lập hóa đơn” để bắt đầu.");
    }

    private void addDashboardGridButton(String leftTitle, String leftSubtitle, Runnable leftAction,
                                        String rightTitle, String rightSubtitle, Runnable rightAction) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addDashboardCell(row, leftTitle, leftSubtitle, leftAction);
        addDashboardCell(row, rightTitle, rightSubtitle, rightAction);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        content.addView(row, params);
    }

    private void selectBottomTab(int tabId) {
        if (bottomNavigation != null && bottomNavigation.getMenu().findItem(tabId) != null) {
            bottomNavigation.getMenu().findItem(tabId).setChecked(true);
        }
        boolean tabChanged = activeTab != tabId;
        activeTab = tabId;
        boolean isInvoices = tabId == TAB_INVOICES;
        boolean isTenants = tabId == TAB_TENANTS;
        if (invoiceFab != null) {
            invoiceFab.setVisibility(isInvoices || isTenants
                    ? android.view.View.VISIBLE : android.view.View.GONE);
            if (isInvoices) {
                invoiceFab.setText("+  Lập hóa đơn");
                invoiceFab.setContentDescription("Lập hóa đơn");
                invoiceFab.setOnClickListener(v -> showCreateInvoice());
            } else if (isTenants) {
                invoiceFab.setText("+  Thêm người thuê mới");
                invoiceFab.setContentDescription("Thêm người thuê mới");
                invoiceFab.setOnClickListener(v -> showAddTenant());
            }
        }
        if (contentContainer != null) {
            if (isInvoices) {
                contentContainer.setBackground(createInvoiceBackdropDrawable());
            } else {
                contentContainer.setBackground(null);
            }
        }
        if (content != null) {
            if (isInvoices) {
                content.setPadding(dp(14), dp(10), dp(14), dp(84));
            } else if (isTenants) {
                content.setPadding(dp(20), dp(12), dp(20), dp(84));
            } else {
                content.setPadding(dp(20), dp(12), dp(20), dp(12));
            }
        }
        if (tabChanged && mainScroll != null) {
            mainScroll.post(() -> mainScroll.scrollTo(0, 0));
        }
    }

    private void hideInvoiceFab() {
        activeTab = 0;
        if (invoiceFab != null) invoiceFab.setVisibility(android.view.View.GONE);
        if (contentContainer != null) contentContainer.setBackground(null);
        if (content != null) content.setPadding(dp(20), dp(12), dp(20), dp(12));
        if (mainScroll != null) {
            mainScroll.post(() -> mainScroll.scrollTo(0, 0));
        }
    }

    private void addDashboardCell(LinearLayout row, String title, String subtitle, Runnable action) {
        Button cell = new Button(this);
        cell.setText(title + "\n" + subtitle);
        cell.setAllCaps(false);
        cell.setTextColor(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{}},
                new int[]{0xFFFFFFFF, 0xFF08766F}));
        cell.setTextSize(14);
        cell.setMinHeight(dp(82));

        android.graphics.drawable.GradientDrawable normalBackground =
                new android.graphics.drawable.GradientDrawable();
        normalBackground.setColor(0xFFFFFFFF);
        normalBackground.setCornerRadius(dp(20));
        normalBackground.setStroke(dp(1), 0xFFB9DED8);
        android.graphics.drawable.GradientDrawable pressedBackground =
                new android.graphics.drawable.GradientDrawable();
        pressedBackground.setColor(0xFF078F83);
        pressedBackground.setCornerRadius(dp(20));
        android.graphics.drawable.StateListDrawable cellBackground =
                new android.graphics.drawable.StateListDrawable();
        cellBackground.addState(new int[]{android.R.attr.state_pressed}, pressedBackground);
        cellBackground.addState(new int[]{}, normalBackground);
        cell.setBackground(cellBackground);
        cell.setElevation(dp(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        params.setMargins(dp(4), 0, dp(4), 0);
        row.addView(cell, params);
        if (action == null) cell.setEnabled(false);
        else cell.setOnClickListener(v -> action.run());
    }

    private void addMenuButton(String title, String description, Runnable action) {
        Button button = new Button(this);
        button.setText(title + "\n" + description);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setMinHeight(dp(72));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        content.addView(button, params);
        button.setOnClickListener(v -> action.run());
    }

    private void showReminders() {
        content.removeAllViews();
        hideInvoiceFab();
        addTitle("Nhắc việc");
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1001);
        }
        int collectionDay = 5;
        int contractDays = 10;
        int residenceDays = 7;
        Cursor savedSettings = database.settings();
        if (savedSettings.moveToFirst()) {
            collectionDay = savedSettings.getInt(4);
            contractDays = savedSettings.getInt(5);
            residenceDays = savedSettings.getInt(6);
        }
        savedSettings.close();
        addMessage("Ngày nhắc thu tiền hằng tháng: " + collectionDay);
        Cursor bills = database.invoices();
        boolean unpaid = false;
        while (bills.moveToNext()) {
            if (bills.getInt(7) == 0) {
                unpaid = true;
                addMessage("Chưa thu: " + bills.getString(1) + ", kỳ "
                        + bills.getInt(2) + "/" + bills.getInt(3) + " — "
                        + formatMoney(bills.getLong(6)));
            }
        }
        bills.close();
        if (!unpaid) addMessage("Không có hóa đơn chưa thu.");
        Cursor tenantCursor = database.tenants("Đang ở");
        boolean tenantAlert = false;
        while (tenantCursor.moveToNext()) {
            String end = tenantCursor.getString(4);
            long daysLeft = daysFromToday(end);
            if (daysLeft <= contractDays) {
                tenantAlert = true;
                addMessage((daysLeft < 0 ? "Hợp đồng đã quá hạn: " : "Hợp đồng sắp hết hạn: ")
                        + tenantCursor.getString(0) + " (" + tenantCursor.getString(2) + "), "
                        + (daysLeft < 0 ? Math.abs(daysLeft) + " ngày quá hạn" : "còn " + daysLeft + " ngày"));
            }
            if (tenantCursor.getInt(7) == 0
                    && daysFromToday(tenantCursor.getString(3)) <= -residenceDays) {
                tenantAlert = true;
                addMessage("Chưa đăng ký cư trú: " + tenantCursor.getString(0)
                        + " (" + tenantCursor.getString(2) + ")");
            }
        }
        tenantCursor.close();
        if (!tenantAlert) addMessage("Không có cảnh báo người thuê.");
    }

    private void showStatistics() {
        content.removeAllViews();
        hideInvoiceFab();
        java.util.Calendar now = java.util.Calendar.getInstance();
        int month = now.get(java.util.Calendar.MONTH) + 1;
        int year = now.get(java.util.Calendar.YEAR);
        addTitle("Thống kê");
        addMessage("Doanh thu đã thu trong tháng " + month + "/" + year
                + " được tính theo các hóa đơn đã đánh dấu đã thu.");
        Cursor summary = database.summary(month, year);
        if (summary.moveToFirst()) {
            addStat("Tổng số phòng", String.valueOf(summary.getInt(0)));
            addStat("Phòng còn trống", String.valueOf(summary.getInt(1)));
            addStat("Doanh thu tháng này", formatMoney(summary.getLong(2)));
            addStat("Tổng tiền chưa thu", formatMoney(summary.getLong(3)));
        }
        summary.close();
        long[] revenues = new long[6];
        String[] labels = new String[6];
        java.util.Calendar chartMonth = (java.util.Calendar) now.clone();
        chartMonth.add(java.util.Calendar.MONTH, -5);
        java.util.HashMap<String, Long> revenueByMonth = new java.util.HashMap<>();
        Cursor monthly = database.paidRevenueByMonth();
        while (monthly.moveToNext()) {
            revenueByMonth.put(monthly.getInt(0) + "-" + monthly.getInt(1), monthly.getLong(2));
        }
        monthly.close();
        for (int i = 0; i < revenues.length; i++) {
            int chartYear = chartMonth.get(java.util.Calendar.YEAR);
            int chartMonthNumber = chartMonth.get(java.util.Calendar.MONTH) + 1;
            labels[i] = String.format(java.util.Locale.getDefault(), "%02d/%02d", chartMonthNumber, chartYear % 100);
            revenues[i] = revenueByMonth.getOrDefault(chartYear + "-" + chartMonthNumber, 0L);
            chartMonth.add(java.util.Calendar.MONTH, 1);
        }
        addMessage("Doanh thu đã thu 6 tháng gần nhất");
        RevenueChartView chart = new RevenueChartView(this, labels, revenues);
        content.addView(chart, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(230)));
        Button invoices = new Button(this);
        invoices.setText("Mở hóa đơn");
        content.addView(invoices);
        invoices.setOnClickListener(v -> showInvoices());
    }

    private void addStat(String label, String value) {
        TextView item = new TextView(this);
        item.setText(label + "\n" + value);
        item.setTextSize(18);
        item.setTextColor(0xFF00796B);
        item.setPadding(dp(16), dp(14), dp(16), dp(14));
        item.setBackgroundColor(0xFFFFFFFF);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        content.addView(item, params);
    }

    private String formatNumber(long value) {
        java.text.DecimalFormatSymbols symbols = new java.text.DecimalFormatSymbols(java.util.Locale.US);
        symbols.setGroupingSeparator('.');
        return new java.text.DecimalFormat("#,###", symbols).format(value);
    }

    private String formatMoney(long value) {
        return formatNumber(value) + " đ";
    }

    private void showRooms() {
        content.removeAllViews();
        selectBottomTab(TAB_ROOMS);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView roomIcon = new TextView(this);
        roomIcon.setText("▣");
        roomIcon.setTextSize(25);
        roomIcon.setTextColor(0xFFFFFFFF);
        roomIcon.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable iconBg = new android.graphics.drawable.GradientDrawable();
        iconBg.setColor(0xFF0D9B8E);
        iconBg.setCornerRadius(dp(15));
        roomIcon.setBackground(iconBg);
        heading.addView(roomIcon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = new TextView(this);
        title.setText("  Quản lý phòng");
        title.setTextSize(25);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(0xFF20283A);
        heading.addView(title);
        content.addView(heading);

        int total = 0, vacant = 0, occupiedCount = 0;
        Cursor allRooms = database.rooms("Tất cả", "");
        while (allRooms.moveToNext()) {
            total++;
            if (allRooms.getInt(4) == 1) occupiedCount++; else vacant++;
        }
        allRooms.close();

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        addRoomFilterChip(filters, "Tất cả", total);
        addRoomFilterChip(filters, "Trống", vacant);
        addRoomFilterChip(filters, "Đang thuê", occupiedCount);
        LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        filterParams.topMargin = dp(12);
        content.addView(filters, filterParams);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(12), 0, dp(4), 0);
        android.graphics.drawable.GradientDrawable searchBg = new android.graphics.drawable.GradientDrawable();
        searchBg.setColor(0xFFFFFFFF);
        searchBg.setCornerRadius(dp(18));
        searchBg.setStroke(dp(1), 0xFFE2EBF0);
        searchRow.setBackground(searchBg);
        searchRow.setElevation(dp(2));
        TextView searchIcon = new TextView(this);
        searchIcon.setText("⌕");
        searchIcon.setTextSize(29);
        searchIcon.setTextColor(0xFF718096);
        searchRow.addView(searchIcon);
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(16);
        search.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        search.setHint("Tìm phòng theo tên...");
        search.setText(roomSearch);
        search.setPadding(dp(8), dp(10), dp(4), dp(10));
        searchRow.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button filterButton = new Button(this);
        filterButton.setText("☷");
        filterButton.setTextSize(23);
        filterButton.setTextColor(0xFF078F83);
        filterButton.setAllCaps(false);
        filterButton.setMinWidth(0);
        filterButton.setMinimumWidth(0);
        filterButton.setPadding(dp(8), 0, dp(8), 0);
        filterButton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        filterButton.setContentDescription("Lọc phòng");
        searchRow.addView(filterButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        searchParams.topMargin = dp(14);
        content.addView(searchRow, searchParams);
        search.setOnEditorActionListener((v, actionId, event) -> {
            roomSearch = search.getText().toString().trim();
            showRooms();
            return true;
        });
        filterButton.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, filterButton);
            for (String option : new String[]{"Tất cả", "Trống", "Đang thuê"}) {
                popup.getMenu().add(option).setOnMenuItemClickListener(item -> {
                    roomFilter = option;
                    roomSearch = search.getText().toString().trim();
                    showRooms();
                    return true;
                });
            }
            popup.show();
        });

        Button add = new Button(this);
        add.setText("+");
        add.setTextSize(32);
        add.setTextColor(0xFFFFFFFF);
        add.setAllCaps(false);
        add.setGravity(Gravity.CENTER);
        add.setPadding(0, 0, 0, dp(4));
        android.graphics.drawable.GradientDrawable addBg = new android.graphics.drawable.GradientDrawable();
        addBg.setColor(0xFFFF9418);
        addBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        add.setBackground(addBg);
        add.setElevation(dp(5));
        add.setContentDescription("Thêm phòng");
        LinearLayout addRow = new LinearLayout(this);
        addRow.setGravity(Gravity.END);
        addRow.addView(add, new LinearLayout.LayoutParams(dp(58), dp(58)));
        LinearLayout.LayoutParams addRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addRowParams.topMargin = dp(12);
        content.addView(addRow, addRowParams);
        add.setOnClickListener(v -> showAddRoom());

        Cursor cursor = database.rooms(roomFilter, roomSearch);
        boolean hasRooms = false;
        while (cursor.moveToNext()) {
            hasRooms = true;
            long roomId = cursor.getLong(0);
            String roomName = cursor.getString(1);
            long roomRent = cursor.getLong(2);
            String roomNote = cursor.getString(3);
            boolean roomOccupied = cursor.getInt(4) == 1;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            android.graphics.drawable.GradientDrawable cardBg = new android.graphics.drawable.GradientDrawable();
            cardBg.setColor(0xFFFFFFFF);
            cardBg.setCornerRadius(dp(20));
            card.setBackground(cardBg);
            card.setElevation(dp(3));

            TextView bed = new TextView(this);
            bed.setText("🛏");
            bed.setTextSize(29);
            bed.setGravity(Gravity.CENTER);
            bed.setTextColor(roomOccupied ? 0xFF078F83 : 0xFF1687D9);
            android.graphics.drawable.GradientDrawable bedBg = new android.graphics.drawable.GradientDrawable();
            bedBg.setColor(roomOccupied ? 0xFFD5F4EE : 0xFFDCEEFF);
            bedBg.setCornerRadius(dp(18));
            bed.setBackground(bedBg);
            card.addView(bed, new LinearLayout.LayoutParams(dp(64), dp(64)));

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);
            details.setPadding(dp(12), 0, 0, 0);
            TextView name = new TextView(this);
            name.setText(roomName);
            name.setTextSize(18);
            name.setTypeface(null, android.graphics.Typeface.BOLD);
            name.setTextColor(0xFF10345F);
            details.addView(name);
            TextView rent = new TextView(this);
            rent.setText("◉  " + String.format(java.util.Locale.getDefault(), "%,d", roomRent) + " đ/tháng");
            rent.setTextSize(14);
            rent.setTextColor(0xFF637B96);
            details.addView(rent);
            String location = roomNote == null ? "" : roomNote;
            if (location.contains(",")) location = location.substring(0, location.indexOf(',')).trim();
            if (location.isEmpty()) location = "⌂  Thông tin tầng chưa có";
            else location = "▦  " + location;
            TextView floor = new TextView(this);
            floor.setText(location);
            floor.setTextSize(14);
            floor.setTextColor(0xFF637B96);
            details.addView(floor);
            TextView status = new TextView(this);
            status.setText(roomOccupied ? "●  Đang thuê" : "●  Còn trống");
            status.setTextSize(13);
            status.setTypeface(null, android.graphics.Typeface.BOLD);
            status.setTextColor(roomOccupied ? 0xFF078443 : 0xFF087DDD);
            status.setPadding(dp(10), dp(5), dp(10), dp(5));
            android.graphics.drawable.GradientDrawable statusBg = new android.graphics.drawable.GradientDrawable();
            statusBg.setColor(roomOccupied ? 0xFFE0F6E7 : 0xFFE3F1FF);
            statusBg.setCornerRadius(dp(20));
            status.setBackground(statusBg);
            LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            statusParams.topMargin = dp(5);
            details.addView(status, statusParams);

            LinearLayout actions = new LinearLayout(this);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            Button edit = roomActionButton("✎  Sửa", 0xFF078F83);
            Button delete = roomActionButton("▤  Xóa", 0xFFFF4A55);
            actions.addView(edit, new LinearLayout.LayoutParams(0, dp(38), 1));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(0, dp(38), 1);
            deleteParams.leftMargin = dp(6);
            actions.addView(delete, deleteParams);
            LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(38));
            actionsParams.topMargin = dp(7);
            details.addView(actions, actionsParams);
            card.addView(details, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            card.setOnClickListener(v -> showRoomDetails(roomId));
            edit.setOnClickListener(v -> showEditRoom(roomId, roomName, roomRent, roomNote));
            delete.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Xóa phòng")
                    .setMessage("Xóa phòng sẽ xóa cả hóa đơn của phòng. Phòng có hồ sơ người thuê sẽ được giữ lại.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xóa", (dialog, which) -> {
                        if (!database.deleteRoom(roomId)) {
                            Toast.makeText(this, "Không thể xóa phòng còn hồ sơ người thuê.", Toast.LENGTH_LONG).show();
                        }
                        showRooms();
                    }).show());
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.topMargin = dp(10);
            content.addView(card, cardParams);
        }
        cursor.close();
        if (!hasRooms) addMessage("Chưa có phòng. Nhấn “+” để bắt đầu.");
    }

    private void addRoomFilterChip(LinearLayout row, String label, int count) {
        boolean selected = label.equals(roomFilter);
        Button chip = new Button(this);
        chip.setText((selected ? "⌂  " : "") + label + "  " + count);
        chip.setAllCaps(false);
        chip.setTextSize(13);
        chip.setTypeface(null, android.graphics.Typeface.BOLD);
        chip.setTextColor(selected ? 0xFFFFFFFF : 0xFF42536B);
        chip.setMinHeight(dp(44));
        chip.setMinimumHeight(dp(44));
        chip.setPadding(dp(8), 0, dp(8), 0);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(selected ? 0xFF0D9B8E : 0xFFFFFFFF);
        bg.setCornerRadius(dp(22));
        if (!selected) bg.setStroke(dp(1), 0xFFDCE5EC);
        chip.setBackground(bg);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(46), 1);
        params.setMargins(dp(2), 0, dp(2), 0);
        row.addView(chip, params);
        chip.setOnClickListener(v -> {
            if (!label.equals(roomFilter)) {
                roomFilter = label;
                showRooms();
            }
        });
    }

    private Button roomActionButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setTypeface(null, android.graphics.Typeface.BOLD);
        button.setTextColor(0xFFFFFFFF);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(4), 0, dp(4), 0);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        button.setBackground(bg);
        return button;
    }


    private void showRoomDetails(long roomId) {
        content.removeAllViews();
        hideInvoiceFab();
        addTitle("Chi tiết phòng");
        Cursor details = database.roomDetails(roomId);
        if (!details.moveToFirst()) {
            details.close();
            addMessage("Không tìm thấy phòng.");
            return;
        }
        String roomName = details.getString(0);
        addMessage(roomName);
        addMessage("Giá thuê: " + formatMoney(details.getLong(1)));
        addMessage("Trạng thái: " + (details.getInt(3) == 1 ? "Đang thuê" : "Trống"));
        if (details.getString(2) != null && !details.getString(2).isEmpty()) addMessage("Ghi chú: " + details.getString(2));
        details.close();

        addMessage("Người đang thuê");
        Cursor tenants = database.roomTenants(roomId);
        if (!tenants.moveToFirst()) addMessage("Phòng hiện không có người thuê.");
        else do {
            addMessage(tenants.getString(0) + " — hợp đồng đến " + tenants.getString(1));
        } while (tenants.moveToNext());
        tenants.close();

        addMessage("Hóa đơn gần đây");
        Cursor invoices = database.roomInvoices(roomId);
        if (!invoices.moveToFirst()) addMessage("Chưa có hóa đơn.");
        else do {
            addMessage(invoices.getInt(0) + "/" + invoices.getInt(1) + " — "
                    + formatMoney(invoices.getLong(2)) + " — "
                    + (invoices.getInt(3) == 1 ? "Đã thu" : "Chưa thu"));
        } while (invoices.moveToNext());
        invoices.close();
        Button openInvoices = new Button(this);
        openInvoices.setText("Xem hóa đơn của phòng này");
        content.addView(openInvoices);
        openInvoices.setOnClickListener(v -> {
            invoiceRoomFilter = roomName;
            invoiceAllMonths = true;
            invoiceStatusFilter = "Tất cả";
            showInvoices();
        });
        Button back = new Button(this);
        back.setText("Quay lại danh sách phòng");
        content.addView(back);
        back.setOnClickListener(v -> showRooms());
    }

    private void showInvoices() {
        content.removeAllViews();
        selectBottomTab(TAB_INVOICES);

        if (invoiceFilterYear == 0) {
            int[] latest = database.latestInvoiceYearMonth();
            if (latest != null) {
                invoiceFilterYear = latest[0];
                invoiceFilterMonth = latest[1];
            } else {
                java.util.Calendar now = java.util.Calendar.getInstance();
                invoiceFilterYear = now.get(java.util.Calendar.YEAR);
                invoiceFilterMonth = now.get(java.util.Calendar.MONTH) + 1;
            }
        }

        // Header: teal receipt icon + title + subtitle
        LinearLayout headerBlock = new LinearLayout(this);
        headerBlock.setOrientation(LinearLayout.HORIZONTAL);
        headerBlock.setGravity(Gravity.CENTER_VERTICAL);
        headerBlock.setPadding(dp(2), dp(2), dp(2), dp(12));

        android.widget.ImageView receiptIcon = new android.widget.ImageView(this);
        receiptIcon.setImageResource(R.drawable.ic_invoice_receipt);
        headerBlock.addView(receiptIcon, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout headerText = new LinearLayout(this);
        headerText.setOrientation(LinearLayout.VERTICAL);
        headerText.setPadding(dp(10), 0, 0, 0);

        TextView screenTitle = new TextView(this);
        screenTitle.setText("Lịch sử hóa đơn");
        screenTitle.setTextSize(23);
        screenTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        screenTitle.setTextColor(0xFF182433);
        headerText.addView(screenTitle);

        TextView screenSubtitle = new TextView(this);
        screenSubtitle.setText("Theo dõi hóa đơn tiền điện, nước...");
        screenSubtitle.setTextSize(13);
        screenSubtitle.setTextColor(0xFF5C6B7A);
        headerText.addView(screenSubtitle, marginTopParams(dp(1)));

        headerBlock.addView(headerText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        content.addView(headerBlock);

        // Filter row 1: separate rounded pill cards for Month and Room
        java.util.ArrayList<String> roomOptions = new java.util.ArrayList<>();
        roomOptions.add("Tất cả");
        Cursor roomsForFilter = database.invoiceRooms();
        while (roomsForFilter.moveToNext()) roomOptions.add(roomsForFilter.getString(1));
        roomsForFilter.close();

        LinearLayout topFilterRow = new LinearLayout(this);
        topFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        topFilterRow.setGravity(Gravity.CENTER_VERTICAL);

        // Month selector pill card
        LinearLayout monthBox = new LinearLayout(this);
        monthBox.setOrientation(LinearLayout.HORIZONTAL);
        monthBox.setGravity(Gravity.CENTER_VERTICAL);
        monthBox.setPadding(dp(4), 0, dp(4), 0);
        android.graphics.drawable.GradientDrawable monthBoxBg = new android.graphics.drawable.GradientDrawable();
        monthBoxBg.setColor(0xFFFFFFFF);
        monthBoxBg.setCornerRadius(dp(24));
        monthBoxBg.setStroke(dp(1), 0xFFE0EDEB);
        monthBox.setBackground(monthBoxBg);
        monthBox.setElevation(dp(3));

        android.widget.ImageView prevMonth = new android.widget.ImageView(this);
        prevMonth.setImageResource(R.drawable.ic_chevron_left);
        prevMonth.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        prevMonth.setPadding(dp(4), dp(12), dp(2), dp(12));
        prevMonth.setContentDescription("Tháng trước");
        prevMonth.setOnClickListener(v -> {
            if (invoiceAllMonths) {
                invoiceAllMonths = false;
            } else if (invoiceFilterMonth <= 1) {
                invoiceFilterMonth = 12;
                invoiceFilterYear--;
            } else {
                invoiceFilterMonth--;
            }
            showInvoices();
        });
        monthBox.addView(prevMonth, new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout monthCenter = new LinearLayout(this);
        monthCenter.setOrientation(LinearLayout.HORIZONTAL);
        monthCenter.setGravity(Gravity.CENTER);
        android.widget.ImageView calIcon = new android.widget.ImageView(this);
        calIcon.setImageResource(R.drawable.ic_calendar_teal);
        monthCenter.addView(calIcon, new LinearLayout.LayoutParams(dp(16), dp(16)));

        TextView monthLabel = new TextView(this);
        monthLabel.setText(invoiceAllMonths
                ? "Tất cả tháng"
                : ("Tháng " + invoiceFilterMonth + "/" + invoiceFilterYear));
        monthLabel.setTextSize(14);
        monthLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        monthLabel.setTextColor(0xFF182433);
        monthLabel.setSingleLine(true);
        monthLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams monthTextParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        monthTextParams.leftMargin = dp(5);
        monthCenter.addView(monthLabel, monthTextParams);
        monthCenter.setOnClickListener(v -> {
            invoiceAllMonths = !invoiceAllMonths;
            showInvoices();
        });
        monthBox.addView(monthCenter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));

        android.widget.ImageView nextMonth = new android.widget.ImageView(this);
        nextMonth.setImageResource(R.drawable.ic_chevron_right);
        nextMonth.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        nextMonth.setPadding(dp(2), dp(12), dp(4), dp(12));
        nextMonth.setContentDescription("Tháng sau");
        nextMonth.setOnClickListener(v -> {
            if (invoiceAllMonths) {
                invoiceAllMonths = false;
            } else if (invoiceFilterMonth >= 12) {
                invoiceFilterMonth = 1;
                invoiceFilterYear++;
            } else {
                invoiceFilterMonth++;
            }
            showInvoices();
        });
        monthBox.addView(nextMonth, new LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams monthBoxParams = new LinearLayout.LayoutParams(0, dp(48), 1.38f);
        monthBoxParams.rightMargin = dp(8);
        topFilterRow.addView(monthBox, monthBoxParams);

        // Room selector pill card
        LinearLayout roomBox = new LinearLayout(this);
        roomBox.setOrientation(LinearLayout.HORIZONTAL);
        roomBox.setGravity(Gravity.CENTER_VERTICAL);
        roomBox.setPadding(dp(7), dp(4), dp(9), dp(4));
        android.graphics.drawable.GradientDrawable roomBoxBg = new android.graphics.drawable.GradientDrawable();
        roomBoxBg.setColor(0xFFFFFFFF);
        roomBoxBg.setCornerRadius(dp(24));
        roomBoxBg.setStroke(dp(1), 0xFFE0EDEB);
        roomBox.setBackground(roomBoxBg);
        roomBox.setElevation(dp(3));

        android.widget.FrameLayout roomIconCircle = new android.widget.FrameLayout(this);
        android.graphics.drawable.GradientDrawable circleBg = new android.graphics.drawable.GradientDrawable();
        circleBg.setColor(0xFFDFF3F0);
        circleBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        roomIconCircle.setBackground(circleBg);
        android.widget.ImageView roomIcon = new android.widget.ImageView(this);
        roomIcon.setImageResource(R.drawable.ic_home_badge);
        android.widget.FrameLayout.LayoutParams roomIconParams = new android.widget.FrameLayout.LayoutParams(
                dp(18), dp(18), Gravity.CENTER);
        roomIconCircle.addView(roomIcon, roomIconParams);
        roomBox.addView(roomIconCircle, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout roomTextCol = new LinearLayout(this);
        roomTextCol.setOrientation(LinearLayout.VERTICAL);
        roomTextCol.setPadding(dp(7), 0, dp(2), 0);
        TextView roomCaption = new TextView(this);
        roomCaption.setText("Phòng");
        roomCaption.setTextSize(10.5f);
        roomCaption.setTextColor(0xFF5C6B7A);
        roomTextCol.addView(roomCaption);

        TextView roomValueView = new TextView(this);
        roomValueView.setText(invoiceRoomFilter);
        roomValueView.setTextSize(13.5f);
        roomValueView.setTypeface(null, android.graphics.Typeface.BOLD);
        roomValueView.setTextColor(0xFF182433);
        roomValueView.setSingleLine(true);
        roomValueView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        roomTextCol.addView(roomValueView);
        roomBox.addView(roomTextCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        android.widget.ImageView roomArrow = new android.widget.ImageView(this);
        roomArrow.setImageResource(R.drawable.ic_chevron_down);
        roomBox.addView(roomArrow, new LinearLayout.LayoutParams(dp(16), dp(16)));

        roomBox.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, roomBox);
            for (String opt : roomOptions) {
                menu.getMenu().add(opt).setOnMenuItemClickListener(item -> {
                    if (!opt.equals(invoiceRoomFilter)) {
                        invoiceRoomFilter = opt;
                        showInvoices();
                    }
                    return true;
                });
            }
            menu.show();
        });
        topFilterRow.addView(roomBox, new LinearLayout.LayoutParams(0, dp(48), 1f));
        content.addView(topFilterRow);

        // Filter row 2: status pill chips with live invoice counts and icons
        int filterMonthParam = invoiceAllMonths ? 0 : invoiceFilterMonth;
        int filterYearParam = invoiceAllMonths ? 0 : invoiceFilterYear;
        int[] counts = database.invoiceStatusCounts(invoiceRoomFilter, filterMonthParam, filterYearParam);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams statusRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusRowParams.topMargin = dp(12);
        statusRowParams.bottomMargin = dp(2);
        addInvoiceStatusChip(statusRow, "Tất cả", counts[0], R.drawable.ic_list_chip, false);
        addInvoiceStatusChip(statusRow, "Chưa thu", counts[1], R.drawable.ic_bolt, false);
        addInvoiceStatusChip(statusRow, "Đã thu", counts[2], R.drawable.ic_check_circle, true);
        content.addView(statusRow, statusRowParams);

        Cursor cursor = database.invoices(
                invoiceRoomFilter, filterMonthParam, filterYearParam, invoiceStatusFilter);
        boolean found = false;
        while (cursor.moveToNext()) {
            found = true;
            long invoiceId = cursor.getLong(0);
            String roomName = cursor.getString(1);
            int invoiceMonth = cursor.getInt(2);
            int invoiceYear = cursor.getInt(3);
            long invoiceTotal = cursor.getLong(6);
            boolean isPaid = cursor.getInt(7) == 1;
            long invoiceElectricityOld = cursor.getLong(8);
            long invoiceElectricityNew = cursor.getLong(9);
            long invoiceWaterOld = cursor.getLong(10);
            long invoiceWaterNew = cursor.getLong(11);
            long invoiceRent = cursor.getLong(12);
            long invoiceElectricityRate = cursor.getLong(13);
            long invoiceWaterRate = cursor.getLong(14);
            long invoiceTrash = cursor.getLong(15);
            long invoiceInternet = cursor.getLong(16);
            long invoiceOther = cursor.getLong(17);
            String paidDate = cursor.getString(18);
            long electricUsed = invoiceElectricityNew - invoiceElectricityOld;
            long waterUsed = invoiceWaterNew - invoiceWaterOld;
            boolean canEditOrDelete = !isPaid && database.isLatestUnpaidInvoice(invoiceId);

            String costDetails = invoiceRent > 0
                    ? "\nTiền phòng: " + formatMoney(invoiceRent)
                    + "\nTiền điện: " + formatMoney(electricUsed * invoiceElectricityRate)
                    + "\nTiền nước: " + formatMoney(waterUsed * invoiceWaterRate)
                    + "\nPhí rác/internet/khác: " + formatMoney(invoiceTrash + invoiceInternet + invoiceOther)
                    : "\nChi tiết giá chưa được lưu cho hóa đơn cũ";
            String detailMessage = roomName + " — " + invoiceMonth + "/" + invoiceYear
                    + "\nĐiện: " + formatNumber(invoiceElectricityOld) + " → " + formatNumber(invoiceElectricityNew) + " (" + electricUsed + " kWh)"
                    + "\nNước: " + formatNumber(invoiceWaterOld) + " → " + formatNumber(invoiceWaterNew) + " (" + waterUsed + " m³)"
                    + costDetails
                    + "\nTổng cộng: " + formatMoney(invoiceTotal)
                    + "\nTrạng thái: " + (isPaid
                    ? "Đã thu" + (paidDate == null ? "" : " ngày " + formatPaidDate(paidDate)) : "Chưa thu");
            String shareText = "HÓA ĐƠN TIỀN PHÒNG\nPhòng: " + roomName
                    + "\nKỳ: " + invoiceMonth + "/" + invoiceYear
                    + "\nĐiện: " + formatNumber(invoiceElectricityOld) + " → " + formatNumber(invoiceElectricityNew) + " (" + electricUsed + " kWh)"
                    + "\nNước: " + formatNumber(invoiceWaterOld) + " → " + formatNumber(invoiceWaterNew) + " (" + waterUsed + " m³)"
                    + costDetails
                    + "\nTổng tiền: " + formatMoney(invoiceTotal)
                    + "\nTrạng thái: " + (isPaid
                    ? "Đã thu" + (paidDate == null ? "" : " ngày " + formatPaidDate(paidDate)) : "Chưa thu");

            Runnable openDetail = () -> showInvoiceDetailDialog(
                    invoiceId, invoiceMonth, invoiceYear, detailMessage, shareText, isPaid, canEditOrDelete,
                    invoiceElectricityOld, invoiceElectricityNew, invoiceWaterOld, invoiceWaterNew,
                    invoiceOther, invoiceRent, invoiceElectricityRate, invoiceWaterRate,
                    invoiceTrash, invoiceInternet);

            Runnable confirmMarkPaid = () -> new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Xác nhận thu tiền")
                    .setMessage("Đánh dấu hóa đơn là đã thu hôm nay?")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Đã thu", (dialog, which) -> {
                        database.markInvoicePaid(invoiceId);
                        showInvoices();
                    }).show();

            // Card container with rounded corners clipped cleanly for tinted footer bar
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            android.graphics.drawable.GradientDrawable cardBg = new android.graphics.drawable.GradientDrawable();
            cardBg.setColor(0xFFFFFFFF);
            cardBg.setCornerRadius(dp(18));
            cardBg.setStroke(dp(1), 0xFFE2EEEC);
            card.setBackground(cardBg);
            card.setElevation(dp(3));
            card.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
            card.setClipToOutline(true);

            LinearLayout cardBody = new LinearLayout(this);
            cardBody.setOrientation(LinearLayout.VERTICAL);
            cardBody.setPadding(dp(12), dp(12), dp(12), dp(10));

            // Section 1: room thumbnail, room name + period, status pill
            LinearLayout roomHeader = new LinearLayout(this);
            roomHeader.setOrientation(LinearLayout.HORIZONTAL);
            roomHeader.setGravity(Gravity.CENTER_VERTICAL);

            android.widget.ImageView roomThumb = new android.widget.ImageView(this);
            roomThumb.setImageResource(R.drawable.img_room_house);
            roomThumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            android.graphics.drawable.GradientDrawable thumbBg = new android.graphics.drawable.GradientDrawable();
            thumbBg.setColor(0xFFDFF2FA);
            thumbBg.setCornerRadius(dp(14));
            roomThumb.setBackground(thumbBg);
            roomThumb.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
            roomThumb.setClipToOutline(true);
            roomHeader.addView(roomThumb, new LinearLayout.LayoutParams(dp(52), dp(52)));

            LinearLayout roomMeta = new LinearLayout(this);
            roomMeta.setOrientation(LinearLayout.VERTICAL);
            roomMeta.setPadding(dp(12), 0, dp(8), 0);

            TextView titleView = new TextView(this);
            titleView.setText(roomName);
            titleView.setTextSize(17.5f);
            titleView.setTypeface(null, android.graphics.Typeface.BOLD);
            titleView.setTextColor(0xFF182433);
            titleView.setSingleLine(true);
            titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            roomMeta.addView(titleView);

            LinearLayout periodRow = new LinearLayout(this);
            periodRow.setOrientation(LinearLayout.HORIZONTAL);
            periodRow.setGravity(Gravity.CENTER_VERTICAL);
            android.widget.ImageView periodCal = new android.widget.ImageView(this);
            periodCal.setImageResource(R.drawable.ic_calendar_teal);
            periodRow.addView(periodCal, new LinearLayout.LayoutParams(dp(13), dp(13)));
            TextView periodText = new TextView(this);
            periodText.setText(invoiceMonth + "/" + invoiceYear);
            periodText.setTextSize(13);
            periodText.setTextColor(0xFF5C6B7A);
            LinearLayout.LayoutParams periodTextParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            periodTextParams.leftMargin = dp(5);
            periodRow.addView(periodText, periodTextParams);
            roomMeta.addView(periodRow, marginTopParams(dp(3)));

            roomHeader.addView(roomMeta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            // Status pill badge with icon
            LinearLayout statusBadge = new LinearLayout(this);
            statusBadge.setOrientation(LinearLayout.HORIZONTAL);
            statusBadge.setGravity(Gravity.CENTER_VERTICAL);
            statusBadge.setPadding(dp(9), dp(5), dp(11), dp(5));
            android.graphics.drawable.GradientDrawable badgeBg = new android.graphics.drawable.GradientDrawable();
            badgeBg.setColor(isPaid ? 0xFFE3F5E7 : 0xFFFFF0DC);
            badgeBg.setCornerRadius(dp(14));
            statusBadge.setBackground(badgeBg);

            android.widget.ImageView badgeIcon = new android.widget.ImageView(this);
            badgeIcon.setImageResource(isPaid ? R.drawable.ic_check_circle : R.drawable.ic_clock_circle);
            badgeIcon.setColorFilter(isPaid ? 0xFF2E7D32 : 0xFFE65100);
            statusBadge.addView(badgeIcon, new LinearLayout.LayoutParams(dp(14), dp(14)));

            TextView badgeLabel = new TextView(this);
            badgeLabel.setText(isPaid ? "Đã thu" : "Chưa thu");
            badgeLabel.setTextSize(12);
            badgeLabel.setTypeface(null, android.graphics.Typeface.BOLD);
            badgeLabel.setTextColor(isPaid ? 0xFF237830 : 0xFFD85A00);
            LinearLayout.LayoutParams badgeLabelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLabelParams.leftMargin = dp(4);
            statusBadge.addView(badgeLabel, badgeLabelParams);
            roomHeader.addView(statusBadge);
            cardBody.addView(roomHeader);

            cardBody.addView(createHairlineDivider(dp(10), dp(8)));

            // Section 2: full-width electricity & water readings (spacious & exact)
            cardBody.addView(createInvoiceMeterRow(
                    R.drawable.ic_bolt, 0xFF2E9B45, "Điện",
                    invoiceElectricityOld, invoiceElectricityNew, electricUsed + " kWh"));
            cardBody.addView(createInvoiceMeterRow(
                    R.drawable.ic_water_drop, 0xFF1E88E5, "Nước",
                    invoiceWaterOld, invoiceWaterNew, waterUsed + " m³"),
                    marginTopParams(dp(5)));

            cardBody.addView(createHairlineDivider(dp(8), dp(8)));

            // Section 3: total amount
            LinearLayout totalRow = new LinearLayout(this);
            totalRow.setOrientation(LinearLayout.HORIZONTAL);
            totalRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView totalLabel = new TextView(this);
            totalLabel.setText("Tổng cộng");
            totalLabel.setTextSize(13.5f);
            totalLabel.setTextColor(0xFF5C6B7A);
            totalRow.addView(totalLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            TextView totalValue = new TextView(this);
            totalValue.setText(formatMoney(invoiceTotal));
            totalValue.setTextSize(20);
            totalValue.setTypeface(null, android.graphics.Typeface.BOLD);
            totalValue.setTextColor(0xFF00796B);
            totalValue.setFontFeatureSettings("tnum");
            totalRow.addView(totalValue);
            cardBody.addView(totalRow);

            card.addView(cardBody);

            // Section 4: full-bleed tinted footer bar with paid date & action pills
            LinearLayout footerBar = new LinearLayout(this);
            footerBar.setOrientation(LinearLayout.HORIZONTAL);
            footerBar.setGravity(Gravity.CENTER_VERTICAL);
            footerBar.setBackgroundColor(isPaid ? 0xFFEEF7F5 : 0xFFFFF6EB);
            footerBar.setPadding(dp(12), dp(8), dp(12), dp(8));

            LinearLayout footerInfo = new LinearLayout(this);
            footerInfo.setOrientation(LinearLayout.HORIZONTAL);
            footerInfo.setGravity(Gravity.CENTER_VERTICAL);
            android.widget.ImageView footerIcon = new android.widget.ImageView(this);
            footerIcon.setImageResource(isPaid ? R.drawable.ic_calendar_check : R.drawable.ic_clock_circle);
            if (!isPaid) footerIcon.setColorFilter(0xFFE65100);
            footerInfo.addView(footerIcon, new LinearLayout.LayoutParams(dp(15), dp(15)));

            TextView footerText = new TextView(this);
            footerText.setText(isPaid
                    ? (paidDate != null && !paidDate.isEmpty() ? "Thu ngày " + formatPaidDate(paidDate) : "Đã thu tiền")
                    : "Chưa thu");
            footerText.setTextSize(12.5f);
            footerText.setTypeface(null, isPaid ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);
            footerText.setTextColor(isPaid ? 0xFF2C4340 : 0xFFC95B00);
            footerText.setSingleLine(true);
            footerText.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams footerTextParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            footerTextParams.leftMargin = dp(6);
            footerInfo.addView(footerText, footerTextParams);
            footerBar.addView(footerInfo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            LinearLayout detailBtn = createInvoiceActionPill(
                    "Chi tiết", R.drawable.ic_eye, 0xFF00796B, 0xFFFFFFFF, 0xFF00897B);
            detailBtn.setOnClickListener(v -> openDetail.run());
            footerBar.addView(detailBtn);

            if (!isPaid) {
                LinearLayout markPaidBtn = createInvoiceActionPill(
                        "Đã thu", R.drawable.ic_check_circle, 0xFFFFFFFF, 0xFF00796B, 0xFF00796B);
                LinearLayout.LayoutParams paidBtnParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                paidBtnParams.leftMargin = dp(6);
                markPaidBtn.setOnClickListener(v -> confirmMarkPaid.run());
                footerBar.addView(markPaidBtn, paidBtnParams);
            }

            card.addView(footerBar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.setOnClickListener(v -> openDetail.run());

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.topMargin = dp(12);
            content.addView(card, cardParams);
        }
        cursor.close();
        if (!found) {
            TextView empty = new TextView(this);
            empty.setText("Không có hóa đơn phù hợp bộ lọc.");
            empty.setTextSize(15);
            empty.setTextColor(0xFF5C6B7A);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(28), dp(12), dp(28));
            content.addView(empty);
        }
    }

    private void showInvoiceDetailDialog(long invoiceId, int invoiceMonth, int invoiceYear,
                                         String detailMessage, String shareText,
                                         boolean isPaid, boolean canEditOrDelete,
                                         long electricityOld, long electricityNew,
                                         long waterOld, long waterNew, long other,
                                         long rent, long electricityRate, long waterRate,
                                         long trash, long internet) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22), dp(8), dp(22), dp(4));

        TextView msg = new TextView(this);
        msg.setText(detailMessage);
        msg.setTextSize(15);
        msg.setTextColor(0xFF20283A);
        msg.setLineSpacing(dp(4), 1f);
        body.addView(msg);

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Hóa đơn " + invoiceMonth + "/" + invoiceYear)
                .setView(body)
                .setPositiveButton("Đóng", null)
                .setNeutralButton("Chia sẻ", (d, w) -> {
                    android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                    intent.setType("text/plain");
                    intent.putExtra(android.content.Intent.EXTRA_TEXT, shareText);
                    startActivity(android.content.Intent.createChooser(intent, "Chia sẻ hóa đơn"));
                })
                .create();

        if (isPaid) {
            Button undoPaid = new Button(this);
            undoPaid.setText("Hủy thu tiền");
            undoPaid.setAllCaps(false);
            undoPaid.setTextSize(14);
            undoPaid.setTypeface(null, android.graphics.Typeface.BOLD);
            undoPaid.setTextColor(0xFFD84315);
            android.graphics.drawable.GradientDrawable undoBg = new android.graphics.drawable.GradientDrawable();
            undoBg.setColor(0xFFFFF1EB);
            undoBg.setCornerRadius(dp(12));
            undoBg.setStroke(dp(1), 0xFFFFCBB6);
            undoPaid.setBackground(undoBg);
            undoPaid.setOnClickListener(v -> {
                dialog.dismiss();
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Hủy ghi nhận thu tiền")
                        .setMessage("Đưa hóa đơn về trạng thái chưa thu?")
                        .setNegativeButton("Giữ nguyên", null)
                        .setPositiveButton("Hủy thu", (d, w) -> {
                            database.unmarkInvoicePaid(invoiceId);
                            showInvoices();
                        }).show();
            });
            body.addView(undoPaid, marginTopParams(dp(16)));
        } else if (canEditOrDelete) {
            LinearLayout editDeleteRow = new LinearLayout(this);
            editDeleteRow.setOrientation(LinearLayout.HORIZONTAL);

            Button editBtn = new Button(this);
            editBtn.setText("Sửa hóa đơn");
            editBtn.setAllCaps(false);
            editBtn.setTextSize(14);
            editBtn.setTypeface(null, android.graphics.Typeface.BOLD);
            editBtn.setTextColor(0xFF00796B);
            android.graphics.drawable.GradientDrawable editBg = new android.graphics.drawable.GradientDrawable();
            editBg.setColor(0xFFE6F4F2);
            editBg.setCornerRadius(dp(12));
            editBtn.setBackground(editBg);
            editBtn.setOnClickListener(v -> {
                dialog.dismiss();
                showEditInvoice(invoiceId, electricityOld, electricityNew, waterOld, waterNew,
                        other, rent, electricityRate, waterRate, trash, internet);
            });
            LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            editParams.rightMargin = dp(8);
            editDeleteRow.addView(editBtn, editParams);

            Button deleteBtn = new Button(this);
            deleteBtn.setText("Xóa hóa đơn");
            deleteBtn.setAllCaps(false);
            deleteBtn.setTextSize(14);
            deleteBtn.setTypeface(null, android.graphics.Typeface.BOLD);
            deleteBtn.setTextColor(0xFFC62828);
            android.graphics.drawable.GradientDrawable delBg = new android.graphics.drawable.GradientDrawable();
            delBg.setColor(0xFFFFEBEE);
            delBg.setCornerRadius(dp(12));
            deleteBtn.setBackground(delBg);
            deleteBtn.setOnClickListener(v -> {
                dialog.dismiss();
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Xóa hóa đơn")
                        .setMessage("Chỉ xóa hóa đơn chưa thu mới nhất của phòng.")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (d, w) -> {
                            database.deleteInvoice(invoiceId);
                            showInvoices();
                        }).show();
            });
            editDeleteRow.addView(deleteBtn, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            body.addView(editDeleteRow, marginTopParams(dp(16)));
        }

        dialog.show();
    }

    private void addInvoiceStatusChip(LinearLayout row, String label, int count,
                                      int iconRes, boolean isLast) {
        boolean selected = label.equals(invoiceStatusFilter);
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(8), 0, dp(8), 0);

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(selected ? 0xFF00897B : 0xFFFFFFFF);
        bg.setCornerRadius(dp(19));
        if (!selected) bg.setStroke(dp(1), 0xFFE0EDEB);
        chip.setBackground(bg);
        chip.setElevation(selected ? dp(3) : dp(2));

        android.widget.ImageView icon = new android.widget.ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(selected ? 0xFFFFFFFF : 0xFF00796B);
        chip.addView(icon, new LinearLayout.LayoutParams(dp(14), dp(14)));

        TextView text = new TextView(this);
        text.setText(label + " (" + count + ")");
        text.setTextSize(12.5f);
        text.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        text.setTextColor(selected ? 0xFFFFFFFF : 0xFF1E2E3E);
        text.setSingleLine(true);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textParams.leftMargin = dp(4);
        chip.addView(text, textParams);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(38), 1f);
        if (!isLast) params.rightMargin = dp(6);
        row.addView(chip, params);
        chip.setOnClickListener(v -> {
            if (!label.equals(invoiceStatusFilter)) {
                invoiceStatusFilter = label;
                showInvoices();
            }
        });
    }

    private LinearLayout createInvoiceMeterRow(int iconRes, int iconTint, String label,
                                               long oldValue, long newValue, String unitText) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        android.widget.ImageView icon = new android.widget.ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(iconTint);
        row.addView(icon, new LinearLayout.LayoutParams(dp(15), dp(15)));

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(13.5f);
        labelView.setTextColor(0xFF4B5C6B);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.leftMargin = dp(6);
        row.addView(labelView, labelParams);

        String reading = formatNumber(oldValue) + " → " + formatNumber(newValue);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(reading);
        sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                0, reading.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.ForegroundColorSpan(0xFF182433),
                0, reading.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int unitStart = sb.length();
        sb.append("  ·  ").append(unitText);
        sb.setSpan(new android.text.style.ForegroundColorSpan(0xFF526373),
                unitStart, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        TextView valueView = new TextView(this);
        valueView.setText(sb);
        valueView.setTextSize(13.5f);
        valueView.setGravity(Gravity.END);
        valueView.setSingleLine(true);
        valueView.setFontFeatureSettings("tnum");
        row.addView(valueView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    private LinearLayout createInvoiceActionPill(String label, int iconRes, int fgColor,
                                                 int bgColor, int strokeColor) {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(11), dp(6), dp(12), dp(6));

        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(16));
        if (strokeColor != bgColor) bg.setStroke(dp(1), strokeColor);
        pill.setBackground(bg);

        android.widget.ImageView icon = new android.widget.ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(fgColor);
        pill.addView(icon, new LinearLayout.LayoutParams(dp(14), dp(14)));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(12.5f);
        text.setTypeface(null, android.graphics.Typeface.BOLD);
        text.setTextColor(fgColor);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textParams.leftMargin = dp(5);
        pill.addView(text, textParams);
        return pill;
    }

    private android.graphics.drawable.Drawable createInvoiceBackdropDrawable() {
        return new android.graphics.drawable.Drawable() {
            private final android.graphics.Paint paint =
                    new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            private final android.graphics.Path path = new android.graphics.Path();

            @Override
            public void draw(android.graphics.Canvas canvas) {
                android.graphics.Rect b = getBounds();
                float w = b.width();
                float h = b.height();
                if (w <= 0 || h <= 0) return;

                // Soft mint-white base
                paint.setColor(0xFFEFF7F6);
                canvas.drawRect(b, paint);

                // Gentle white-mint curved wash at the top
                paint.setColor(0xAAF8FDFC);
                path.reset();
                path.moveTo(0, 0);
                path.lineTo(w, 0);
                path.lineTo(w, h * 0.16f);
                path.cubicTo(w * 0.72f, h * 0.09f, w * 0.30f, h * 0.24f, 0, h * 0.14f);
                path.close();
                canvas.drawPath(path, paint);

                // Soft teal-mint decorative wave at the bottom above the navigation bar
                paint.setColor(0xFFD5EDE9);
                path.reset();
                path.moveTo(0, h * 0.90f);
                path.cubicTo(w * 0.28f, h * 0.85f, w * 0.65f, h * 0.96f, w, h * 0.87f);
                path.lineTo(w, h);
                path.lineTo(0, h);
                path.close();
                canvas.drawPath(path, paint);
            }

            @Override
            public void setAlpha(int alpha) { paint.setAlpha(alpha); }

            @Override
            public void setColorFilter(android.graphics.ColorFilter colorFilter) {
                paint.setColorFilter(colorFilter);
            }

            @Override
            public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
        };
    }

    private android.view.View createHairlineDivider(int topMarginPx, int bottomMarginPx) {
        android.view.View divider = new android.view.View(this);
        divider.setBackgroundColor(0xFFEDF4F2);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        params.topMargin = topMarginPx;
        params.bottomMargin = bottomMarginPx;
        divider.setLayoutParams(params);
        return divider;
    }

    private LinearLayout.LayoutParams marginTopParams(int topMarginPx) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = topMarginPx;
        return params;
    }

    private String formatPaidDate(String isoDate) {
        if (isoDate == null) return "";
        String[] parts = isoDate.split("-");
        if (parts.length == 3) return parts[2] + "/" + parts[1] + "/" + parts[0];
        return isoDate;
    }

    private void showCreateInvoice() {
        Cursor roomCursor = database.occupiedInvoiceRooms();
        java.util.ArrayList<Long> roomIds = new java.util.ArrayList<>();
        java.util.ArrayList<Long> rents = new java.util.ArrayList<>();
        java.util.ArrayList<String> roomNames = new java.util.ArrayList<>();
        while (roomCursor.moveToNext()) {
            roomIds.add(roomCursor.getLong(0)); roomNames.add(roomCursor.getString(1)); rents.add(roomCursor.getLong(2));
        }
        roomCursor.close();
        if (roomIds.isEmpty()) {
            Toast.makeText(this, "Cần có phòng đang được thuê để lập hóa đơn.", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        Spinner room = new Spinner(this);
        room.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roomNames));
        form.addView(room);
        java.util.Calendar today = java.util.Calendar.getInstance();
        EditText month = numericField("Tháng (1–12)", String.valueOf(today.get(java.util.Calendar.MONTH) + 1));
        EditText year = numericField("Năm", String.valueOf(today.get(java.util.Calendar.YEAR)));
        form.addView(month); form.addView(year);
        EditText electricityOld = numericField("Chỉ số điện cũ", "");
        EditText electricityNew = numericField("Chỉ số điện mới", "");
        EditText waterOld = numericField("Chỉ số nước cũ", "");
        EditText waterNew = numericField("Chỉ số nước mới", "");
        EditText otherFee = numericField("Phí khác", "0");
        form.addView(electricityOld); form.addView(electricityNew);
        form.addView(waterOld); form.addView(waterNew); form.addView(otherFee);
        android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        int electricRate = prefs.getInt("electric", 3500);
        int waterRate = prefs.getInt("water", 15000);
        int trash = prefs.getInt("trash", 20000);
        int internet = prefs.getInt("internet", 50000);
        populateOldReadings(roomIds.get(0), electricityOld, waterOld);
        room.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                populateOldReadings(roomIds.get(position), electricityOld, waterOld);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Lập hóa đơn").setView(form)
                .setPositiveButton("Tính tiền", (dialog, which) -> {
                    try {
                        int invoiceMonth = Integer.parseInt(month.getText().toString().trim());
                        int invoiceYear = Integer.parseInt(year.getText().toString().trim());
                        long eOld = Long.parseLong(electricityOld.getText().toString().trim());
                        long eNew = Long.parseLong(electricityNew.getText().toString().trim());
                        long wOld = Long.parseLong(waterOld.getText().toString().trim());
                        long wNew = Long.parseLong(waterNew.getText().toString().trim());
                        long extra = Long.parseLong(otherFee.getText().toString().trim());
                        if (invoiceMonth < 1 || invoiceMonth > 12 || invoiceYear < 2000 || eOld < 0 || wOld < 0
                                || eNew < eOld || wNew < wOld || extra < 0) {
                            Toast.makeText(this, "Chỉ số mới phải lớn hơn hoặc bằng chỉ số cũ.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        long rent = rents.get(room.getSelectedItemPosition());
                        long electricityCost = (eNew-eOld) * electricRate;
                        long waterCost = (wNew-wOld) * waterRate;
                        long total = rent + electricityCost + waterCost + trash + internet + extra;
                        String summary = "Tiền phòng: " + formatMoney(rent)
                                + "\nTiền điện: " + formatMoney(electricityCost)
                                + "\nTiền nước: " + formatMoney(waterCost)
                                + "\nPhí rác: " + formatMoney(trash)
                                + "\nPhí internet: " + formatMoney(internet)
                                + "\nPhí khác: " + formatMoney(extra)
                                + "\nTổng tiền: " + formatMoney(total);
                        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Xác nhận hóa đơn")
                                .setMessage(summary).setNegativeButton("Quay lại", null)
                                .setPositiveButton("Lưu", (confirm, confirmWhich) -> {
                                    long result = database.addInvoice(roomIds.get(room.getSelectedItemPosition()),
                                            invoiceMonth, invoiceYear, eOld, eNew, wOld, wNew, rent,
                                            electricRate, waterRate, trash, internet, extra, total);
                                    if (result == -1) {
                                        invoiceRoomFilter = roomNames.get(room.getSelectedItemPosition());
                                        invoiceFilterMonth = invoiceMonth;
                                        invoiceFilterYear = invoiceYear;
                                        invoiceAllMonths = false;
                                        invoiceStatusFilter = "Tất cả";
                                        Toast.makeText(this, "Kỳ này đã có hóa đơn; đã mở hóa đơn hiện tại.", Toast.LENGTH_SHORT).show();
                                        showInvoices();
                                    } else {
                                        Toast.makeText(this, "Đã lưu hóa đơn.", Toast.LENGTH_SHORT).show();
                                        showInvoices();
                                    }
                                }).show();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Nhập đủ chỉ số và kiểm tra tháng, năm.", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Hủy", null).show();
    }

    private void populateOldReadings(long roomId, EditText electricityOld, EditText waterOld) {
        Cursor readings = database.lastMeterReadings(roomId);
        if (readings.moveToFirst()) {
            electricityOld.setText(String.valueOf(readings.getLong(0)));
            waterOld.setText(String.valueOf(readings.getLong(1)));
        } else {
            electricityOld.setText("");
            waterOld.setText("");
        }
        readings.close();
    }

    private void showEditInvoice(long invoiceId, long electricityOldValue, long electricityNewValue,
                                 long waterOldValue, long waterNewValue, long otherValue,
                                 long rent, long electricityRate, long waterRate, long trash, long internet) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText electricityOld = numericField("Chỉ số điện cũ", String.valueOf(electricityOldValue));
        EditText electricityNew = numericField("Chỉ số điện mới", String.valueOf(electricityNewValue));
        EditText waterOld = numericField("Chỉ số nước cũ", String.valueOf(waterOldValue));
        EditText waterNew = numericField("Chỉ số nước mới", String.valueOf(waterNewValue));
        EditText other = numericField("Phí khác", String.valueOf(otherValue));
        form.addView(electricityOld); form.addView(electricityNew);
        form.addView(waterOld); form.addView(waterNew); form.addView(other);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Sửa hóa đơn chưa thu")
                .setView(form).setNegativeButton("Hủy", null)
                .setPositiveButton("Tính và lưu", (dialog, which) -> {
                    try {
                        long eOld = Long.parseLong(electricityOld.getText().toString());
                        long eNew = Long.parseLong(electricityNew.getText().toString());
                        long wOld = Long.parseLong(waterOld.getText().toString());
                        long wNew = Long.parseLong(waterNew.getText().toString());
                        long extra = Long.parseLong(other.getText().toString());
                        if (eOld < 0 || wOld < 0 || eNew < eOld || wNew < wOld || extra < 0) {
                            Toast.makeText(this, "Chỉ số mới phải lớn hơn hoặc bằng chỉ số cũ.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        long total = rent + (eNew-eOld)*electricityRate + (wNew-wOld)*waterRate + trash + internet + extra;
                        boolean updated = database.updateInvoice(invoiceId, eOld, eNew, wOld, wNew, extra, total);
                        Toast.makeText(this, updated ? "Đã cập nhật hóa đơn" : "Hóa đơn không còn đủ điều kiện sửa",
                                Toast.LENGTH_SHORT).show();
                        showInvoices();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Nhập các chỉ số hợp lệ.", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private EditText numericField(String hint, String value) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setText(value);
        return field;
    }

    private void showTenants() {
        content.removeAllViews();
        selectBottomTab(TAB_TENANTS);

        TextView title = new TextView(this);
        title.setText("Quản lý người thuê");
        title.setTextSize(25);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(0xFF202020);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        title.setPadding(dp(2), dp(10), dp(2), dp(12));
        content.addView(title);

        int contractDays = reminderSetting(5, 10);
        int residenceDays = reminderSetting(6, 7);
        Cursor alertCounts = database.tenantAlertCounts(contractDays, residenceDays);
        int expiring = 0;
        int residenceAlerts = 0;
        if (alertCounts.moveToFirst()) {
            expiring = alertCounts.isNull(0) ? 0 : alertCounts.getInt(0);
            residenceAlerts = alertCounts.isNull(1) ? 0 : alertCounts.getInt(1);
        }
        alertCounts.close();

        if (expiring + residenceAlerts > 0) {
            LinearLayout alert = new LinearLayout(this);
            alert.setGravity(Gravity.CENTER_VERTICAL);
            alert.setPadding(dp(12), dp(10), dp(10), dp(10));
            android.graphics.drawable.GradientDrawable alertBg = new android.graphics.drawable.GradientDrawable();
            alertBg.setColor(0xFFFFF3DF);
            alertBg.setCornerRadius(dp(20));
            alertBg.setStroke(dp(1), 0xFFFFC66E);
            alert.setBackground(alertBg);

            TextView warningIcon = new TextView(this);
            warningIcon.setText("⚠");
            warningIcon.setTextSize(25);
            warningIcon.setTextColor(0xFFF07800);
            warningIcon.setGravity(Gravity.CENTER);
            alert.addView(warningIcon, new LinearLayout.LayoutParams(dp(42), dp(48)));

            LinearLayout alertText = new LinearLayout(this);
            alertText.setOrientation(LinearLayout.VERTICAL);
            TextView contracts = new TextView(this);
            contracts.setText(expiring + " hợp đồng sắp hết hạn");
            contracts.setTextSize(15);
            contracts.setTextColor(0xFFE85D00);
            TextView residence = new TextView(this);
            residence.setText(residenceAlerts + " người chưa đăng ký cư trú");
            residence.setTextSize(15);
            residence.setTextColor(0xFFE85D00);
            alertText.addView(contracts);
            alertText.addView(residence);
            alert.addView(alertText, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            Button viewAlerts = new Button(this);
            viewAlerts.setText("Xem chi tiết  ›");
            viewAlerts.setAllCaps(false);
            viewAlerts.setTextSize(15);
            viewAlerts.setTypeface(null, android.graphics.Typeface.BOLD);
            viewAlerts.setTextColor(0xFF078F83);
            viewAlerts.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            alert.addView(viewAlerts);
            LinearLayout.LayoutParams alertParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alertParams.bottomMargin = dp(12);
            content.addView(alert, alertParams);
            viewAlerts.setOnClickListener(v -> {
                tenantFilterIds = new java.util.HashSet<>();
                Cursor matches = database.tenantsNeedingAttention(contractDays, residenceDays);
                while (matches.moveToNext()) tenantFilterIds.add(matches.getLong(0));
                matches.close();
                showTenants();
            });
        }

        if (tenantFilterIds != null) {
            Button clearFilter = new Button(this);
            clearFilter.setText("Bỏ lọc cảnh báo");
            clearFilter.setAllCaps(false);
            clearFilter.setTextColor(0xFF078F83);
            clearFilter.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            content.addView(clearFilter);
            clearFilter.setOnClickListener(v -> {
                tenantFilterIds = null;
                showTenants();
            });
        }

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        addTenantFilterChip(filters, "Đang ở");
        addTenantFilterChip(filters, "Đã trả phòng");
        addTenantFilterChip(filters, "Tất cả");
        LinearLayout.LayoutParams filtersParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        filtersParams.bottomMargin = dp(10);
        content.addView(filters, filtersParams);

        Cursor cursor = database.tenants(tenantStatusFilter);
        boolean found = false;
        while (cursor.moveToNext()) {
            long tenantId = cursor.getLong(9);
            if (tenantFilterIds != null && !tenantFilterIds.contains(tenantId)) continue;
            found = true;
            long tenantDeposit = cursor.getLong(5);
            long tenantRoomId = cursor.getLong(10);
            String tenantName = cursor.getString(0);
            String tenantPhone = cursor.getString(1);
            String tenantRoom = cursor.getString(2);
            String tenantContractEnd = cursor.getString(4);
            String tenantGender = cursor.getString(11) == null
                    ? "Chưa cập nhật" : cursor.getString(11);
            boolean renting = cursor.getInt(6) == 1;
            boolean residenceRegistered = cursor.getInt(7) == 1;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(10));
            android.graphics.drawable.GradientDrawable cardBg = new android.graphics.drawable.GradientDrawable();
            cardBg.setColor(0xFFFFFFFF);
            cardBg.setCornerRadius(dp(22));
            card.setBackground(cardBg);
            card.setElevation(dp(3));

            LinearLayout profileRow = new LinearLayout(this);
            profileRow.setGravity(Gravity.CENTER_VERTICAL);
            android.view.View avatar = createTenantAvatar(tenantGender);
            avatar.setContentDescription("Ảnh minh họa người thuê " + tenantName
                    + ", giới tính " + tenantGender);
            profileRow.addView(avatar, new LinearLayout.LayoutParams(dp(62), dp(62)));
            LinearLayout profileDetails = new LinearLayout(this);
            profileDetails.setOrientation(LinearLayout.VERTICAL);
            profileDetails.setPadding(dp(10), 0, 0, 0);
            profileRow.addView(profileDetails, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = new TextView(this);
            name.setText(tenantName);
            name.setTextSize(20);
            name.setTypeface(null, android.graphics.Typeface.BOLD);
            name.setTextColor(0xFF252525);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            nameRow.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            String contractAlert = renting ? contractAlertLabel(tenantContractEnd) : "";
            String mainStatus;
            int mainTextColor;
            int mainBgColor;
            if (!contractAlert.isEmpty()) {
                mainStatus = contractAlert;
                mainTextColor = 0xFFE45A00;
                mainBgColor = 0xFFFFF0DA;
            } else if (renting && !residenceRegistered) {
                mainStatus = "Chưa đăng ký cư trú";
                mainTextColor = 0xFF7B2AA6;
                mainBgColor = 0xFFF4E5F7;
            } else if (renting) {
                mainStatus = "Đang ở";
                mainTextColor = 0xFF2F7D3A;
                mainBgColor = 0xFFE7F4E8;
            } else {
                mainStatus = "Đã trả phòng";
                mainTextColor = 0xFF637083;
                mainBgColor = 0xFFEDF0F3;
            }
            TextView status = tenantStatusBadge(mainStatus, mainTextColor, mainBgColor);
            if (renting && !residenceRegistered) {
                status.setOnClickListener(v -> showRegisterResidence(tenantId));
                status.setContentDescription("Chạm để đánh dấu đã đăng ký cư trú");
            }
            nameRow.addView(status);
            profileDetails.addView(nameRow);

            TextView roomPhone = new TextView(this);
            roomPhone.setText(tenantRoom + " · " + (tenantPhone == null ? "" : tenantPhone)
                    + " · " + tenantGender);
            roomPhone.setTextSize(15);
            roomPhone.setTextColor(0xFF737373);
            roomPhone.setSingleLine(true);
            roomPhone.setEllipsize(android.text.TextUtils.TruncateAt.END);
            profileDetails.addView(roomPhone);

            TextView contractDeposit = new TextView(this);
            contractDeposit.setText("Hợp đồng đến " + tenantContractEnd + " · Cọc " + formatMoney(tenantDeposit));
            contractDeposit.setTextSize(15);
            contractDeposit.setTextColor(0xFF737373);
            contractDeposit.setSingleLine(true);
            contractDeposit.setEllipsize(android.text.TextUtils.TruncateAt.END);
            profileDetails.addView(contractDeposit);

            if (renting && (residenceRegistered || !contractAlert.isEmpty())) {
                String residenceText = residenceRegistered
                        ? "✓  Đã đăng ký cư trú" : "★  Chưa đăng ký cư trú";
                int residenceTextColor = residenceRegistered ? 0xFF347C3C : 0xFF7B2AA6;
                int residenceBgColor = residenceRegistered ? 0xFFE7F4E8 : 0xFFF4E5F7;
                TextView residenceBadge = tenantStatusBadge(
                        residenceText, residenceTextColor, residenceBgColor);
                LinearLayout.LayoutParams residenceParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                residenceParams.topMargin = dp(5);
                profileDetails.addView(residenceBadge, residenceParams);
            }
            card.addView(profileRow);

            LinearLayout actions = new LinearLayout(this);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            actions.setPadding(dp(3), 0, dp(3), 0);
            android.graphics.drawable.GradientDrawable actionBarBg =
                    new android.graphics.drawable.GradientDrawable();
            actionBarBg.setColor(0xFFFFFFFF);
            actionBarBg.setCornerRadius(dp(18));
            actionBarBg.setStroke(dp(1), 0xFFE4EDF0);
            actions.setBackground(actionBarBg);

            Button editTenant = tenantActionButton("Sửa hồ sơ", 0xFF078F83);
            editTenant.setOnClickListener(v -> showEditTenant(tenantId, tenantName, tenantPhone,
                    tenantContractEnd, tenantDeposit, tenantGender));
            actions.addView(editTenant, new LinearLayout.LayoutParams(0, dp(38), 1f));

            if (renting) {
                actions.addView(tenantActionDivider(), new LinearLayout.LayoutParams(dp(1), dp(20)));
                Button extend = tenantActionButton("Gia hạn", 0xFF1686D2);
                extend.setOnClickListener(v -> showExtendContract(tenantId, tenantContractEnd));
                actions.addView(extend, new LinearLayout.LayoutParams(0, dp(38), 1f));
                actions.addView(tenantActionDivider(), new LinearLayout.LayoutParams(dp(1), dp(20)));

                Button checkout = tenantActionButton("Trả phòng", 0xFFE34545);
                checkout.setOnClickListener(v -> {
                    boolean unpaid = database.hasUnpaidInvoices(tenantRoomId);
                    String message = "Tiền cọc cần hoàn lại: " + formatMoney(tenantDeposit)
                            + (unpaid ? "\nCảnh báo: phòng còn hóa đơn chưa thu." : "");
                    new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Xác nhận trả phòng")
                            .setMessage(message).setNegativeButton("Hủy", null)
                            .setPositiveButton("Xác nhận", (dialog, which) -> {
                                database.checkoutTenant(tenantId);
                                showTenants();
                            }).show();
                });
                actions.addView(checkout, new LinearLayout.LayoutParams(0, dp(38), 1f));
            } else {
                actions.addView(tenantActionDivider(), new LinearLayout.LayoutParams(dp(1), dp(20)));
                Button delete = tenantActionButton("Xóa hồ sơ", 0xFFE34545);
                delete.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Xóa hồ sơ người thuê")
                        .setMessage("Hóa đơn của phòng vẫn được giữ lại.")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (dialog, which) -> {
                            database.deleteTenant(tenantId);
                            showTenants();
                        }).show());
                actions.addView(delete, new LinearLayout.LayoutParams(0, dp(38), 1f));
            }
            LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
            actionsParams.topMargin = dp(8);
            card.addView(actions, actionsParams);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(10);
            content.addView(card, cardParams);
        }
        cursor.close();
        if (!found) {
            addMessage(tenantFilterIds != null
                    ? "Không có người thuê phù hợp với cảnh báo."
                    : "Chưa có người thuê.");
        }


    }

    private android.view.View createTenantAvatar(String gender) {
        boolean female = "Nữ".equals(gender);
        boolean male = "Nam".equals(gender);
        int shirtColor = female ? 0xFFE9799B : male ? 0xFF319AC2 : 0xFF7C98A0;
        int hairColor = female ? 0xFF56372F : 0xFF302A2A;
        int skinColor = 0xFFF3C5A6;

        return new android.view.View(this) {
            private final android.graphics.Paint paint =
                    new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                float size = Math.min(getWidth(), getHeight());
                float scale = size / 48f;
                canvas.save();
                canvas.translate((getWidth() - size) / 2f, (getHeight() - size) / 2f);
                canvas.scale(scale, scale);

                android.graphics.Path clip = new android.graphics.Path();
                clip.addCircle(24, 24, 23.5f, android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);

                paint.setStyle(android.graphics.Paint.Style.FILL);
                paint.setColor(0xFFD2F2EB);
                canvas.drawCircle(24, 24, 24, paint);

                paint.setColor(shirtColor);
                android.graphics.Path shoulders = new android.graphics.Path();
                shoulders.moveTo(5, 49);
                shoulders.lineTo(8, 41);
                shoulders.quadTo(12, 34, 20, 33);
                shoulders.lineTo(28, 33);
                shoulders.quadTo(36, 35, 40, 42);
                shoulders.lineTo(43, 49);
                shoulders.close();
                canvas.drawPath(shoulders, paint);

                paint.setColor(skinColor);
                canvas.drawRoundRect(20, 27, 28, 37, 3, 3, paint);
                canvas.drawCircle(15, 20, 2.5f, paint);
                canvas.drawCircle(33, 20, 2.5f, paint);

                paint.setColor(hairColor);
                if (female) {
                    android.graphics.Path longHair = new android.graphics.Path();
                    longHair.moveTo(14, 21);
                    longHair.quadTo(10, 7, 23, 7);
                    longHair.quadTo(37, 7, 35, 22);
                    longHair.lineTo(35, 32);
                    longHair.quadTo(33, 37, 30, 32);
                    longHair.lineTo(30, 19);
                    longHair.lineTo(18, 19);
                    longHair.lineTo(18, 32);
                    longHair.quadTo(15, 37, 13, 32);
                    longHair.close();
                    canvas.drawPath(longHair, paint);
                } else {
                    android.graphics.Path shortHair = new android.graphics.Path();
                    shortHair.moveTo(15, 19);
                    shortHair.quadTo(13, 9, 23, 8);
                    shortHair.quadTo(33, 8, 34, 18);
                    shortHair.quadTo(29, 17, 25, 13);
                    shortHair.quadTo(21, 18, 15, 19);
                    shortHair.close();
                    canvas.drawPath(shortHair, paint);
                }

                paint.setColor(skinColor);
                canvas.drawCircle(24, 20, 9, paint);

                paint.setColor(hairColor);
                android.graphics.Path fringe = new android.graphics.Path();
                if (female) {
                    fringe.moveTo(15, 18);
                    fringe.quadTo(17, 9, 24, 10);
                    fringe.quadTo(31, 9, 33, 18);
                    fringe.quadTo(28, 16, 25, 13);
                    fringe.quadTo(21, 17, 15, 18);
                } else {
                    fringe.moveTo(15, 17);
                    fringe.quadTo(17, 10, 23, 10);
                    fringe.quadTo(29, 10, 33, 17);
                    fringe.quadTo(28, 16, 25, 13);
                    fringe.quadTo(21, 17, 15, 17);
                }
                fringe.close();
                canvas.drawPath(fringe, paint);

                paint.setColor(0xFF493A35);
                canvas.drawCircle(21, 21, 0.8f, paint);
                canvas.drawCircle(27, 21, 0.8f, paint);

                paint.setColor(0xFFB96D63);
                paint.setStyle(android.graphics.Paint.Style.STROKE);
                paint.setStrokeWidth(0.8f);
                paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                android.graphics.Path smile = new android.graphics.Path();
                smile.moveTo(22, 25);
                smile.quadTo(24, 27, 26, 25);
                canvas.drawPath(smile, paint);
                paint.setStyle(android.graphics.Paint.Style.FILL);

                canvas.restore();
            }
        };
    }

    private void addTenantFilterChip(LinearLayout row, String label) {
        boolean selected = label.equals(tenantStatusFilter);
        Button chip = new Button(this);
        chip.setText(label);
        chip.setAllCaps(false);
        chip.setTextSize(14);
        chip.setTypeface(null, android.graphics.Typeface.BOLD);
        chip.setTextColor(selected ? 0xFF075F59 : 0xFF333333);
        chip.setMinHeight(dp(44));
        chip.setMinimumHeight(dp(44));
        chip.setPadding(dp(10), 0, dp(10), 0);
        android.graphics.drawable.GradientDrawable background =
                new android.graphics.drawable.GradientDrawable();
        background.setColor(selected ? 0xFFB8E6E0 : 0xFFFFFFFF);
        background.setCornerRadius(dp(16));
        if (!selected) background.setStroke(dp(1), 0xFFB9C7CC);
        chip.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        params.rightMargin = dp(8);
        row.addView(chip, params);
        chip.setOnClickListener(v -> {
            if (!label.equals(tenantStatusFilter)) {
                tenantStatusFilter = label;
                showTenants();
            }
        });
    }

    private TextView tenantStatusBadge(String text, int foreground, int backgroundColor) {
        TextView badge = new TextView(this);
        badge.setText(text);
        badge.setTextSize(13);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        badge.setTextColor(foreground);
        badge.setSingleLine(true);
        badge.setPadding(dp(10), dp(5), dp(10), dp(5));
        android.graphics.drawable.GradientDrawable background =
                new android.graphics.drawable.GradientDrawable();
        background.setColor(backgroundColor);
        background.setCornerRadius(dp(20));
        badge.setBackground(background);
        return badge;
    }

    private Button tenantActionButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(12);
        button.setTypeface(null, android.graphics.Typeface.BOLD);
        button.setTextColor(color);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(2), 0, dp(2), 0);
        button.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        return button;
    }

    private android.view.View tenantActionDivider() {
        android.view.View divider = new android.view.View(this);
        divider.setBackgroundColor(0xFFBFD7DB);
        return divider;
    }

    private void showRegisterResidence(long tenantId) {
        EditText date = textField("Ngày đăng ký (yyyy-MM-dd)");
        date.setText(new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(new java.util.Date()));
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Đăng ký cư trú")
                .setView(date).setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String value = date.getText().toString().trim();
                    if (!isValidDate(value)) {
                        Toast.makeText(this, "Nhập ngày theo dạng yyyy-MM-dd.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    database.markResidenceRegistered(tenantId, value);
                    showTenants();
                }).show();
    }

    private String contractAlertLabel(String endDate) {
        long days = daysFromToday(endDate);
        int threshold = reminderSetting(5, 10);
        if (days < 0) return "Quá hạn hợp đồng " + Math.abs(days) + " ngày";
        if (days <= threshold) return "Còn " + days + " ngày";
        return "";
    }

    private String residenceAlertLabel(String moveInDate) {
        long days = daysFromToday(moveInDate);
        int threshold = reminderSetting(6, 7);
        return days >= threshold ? "Chưa đăng ký cư trú (" + days + " ngày)" : "";
    }

    private long daysFromToday(String dateText) {
        if (dateText == null || dateText.trim().isEmpty()) return Long.MAX_VALUE;
        try {
            java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            format.setLenient(false);
            java.util.Date date = format.parse(dateText);
            java.util.Calendar target = java.util.Calendar.getInstance();
            target.setTime(date);
            java.util.Calendar today = java.util.Calendar.getInstance();
            target.set(java.util.Calendar.HOUR_OF_DAY, 0); target.set(java.util.Calendar.MINUTE, 0);
            target.set(java.util.Calendar.SECOND, 0); target.set(java.util.Calendar.MILLISECOND, 0);
            today.set(java.util.Calendar.HOUR_OF_DAY, 0); today.set(java.util.Calendar.MINUTE, 0);
            today.set(java.util.Calendar.SECOND, 0); today.set(java.util.Calendar.MILLISECOND, 0);
            return (target.getTimeInMillis() - today.getTimeInMillis()) / 86400000L;
        } catch (java.text.ParseException e) {
            return Long.MAX_VALUE;
        }
    }

    private int reminderSetting(int column, int defaultValue) {
        Cursor settings = database.settings();
        int value = settings.moveToFirst() ? settings.getInt(column) : defaultValue;
        settings.close();
        return value;
    }

    private boolean isValidDate(String value) {
        if (value == null || !value.matches("\\d{4}-\\d{2}-\\d{2}")) return false;
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        format.setLenient(false);
        try {
            java.util.Date parsed = format.parse(value);
            return parsed != null && value.equals(format.format(parsed));
        } catch (java.text.ParseException e) {
            return false;
        }
    }

    private void showEditTenant(long tenantId, String currentName, String currentPhone,
                                String currentEnd, long currentDeposit, String currentGender) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = textField("Họ tên");
        name.setText(currentName);
        EditText phone = textField("Số điện thoại");
        phone.setText(currentPhone == null ? "" : currentPhone);
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        TextView genderLabel = new TextView(this);
        genderLabel.setText("Giới tính");
        genderLabel.setTextSize(14);
        genderLabel.setTextColor(0xFF626B78);
        Spinner gender = new Spinner(this);
        String[] genderOptions = {"Nam", "Nữ", "Chưa cập nhật"};
        gender.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, genderOptions));
        int genderSelection = java.util.Arrays.asList(genderOptions).indexOf(currentGender);
        gender.setSelection(genderSelection >= 0 ? genderSelection : 2);
        EditText end = textField("Ngày hết hạn hợp đồng (yyyy-MM-dd)");
        end.setText(currentEnd == null ? "" : currentEnd);
        EditText deposit = numericField("Tiền đặt cọc", String.valueOf(currentDeposit));
        form.addView(name);
        form.addView(phone);
        form.addView(genderLabel);
        form.addView(gender);
        form.addView(end);
        form.addView(deposit);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Sửa hồ sơ người thuê")
                .setView(form).setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tenantName = name.getText().toString().trim();
                    String contractEnd = end.getText().toString().trim();
                    try {
                        long amount = Long.parseLong(deposit.getText().toString().trim());
                        if (tenantName.isEmpty() || !isValidDate(contractEnd)
                                || amount < 0 || !database.updateTenant(tenantId, tenantName,
                                phone.getText().toString().trim(), contractEnd, amount,
                                genderOptions[gender.getSelectedItemPosition()])) {
                            Toast.makeText(this, "Kiểm tra họ tên, ngày hợp đồng và tiền cọc.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        showTenants();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Tiền cọc không hợp lệ.", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showExtendContract(long tenantId, String currentEnd) {
        EditText end = textField("Ngày hết hạn mới (yyyy-MM-dd)");
        end.setText(currentEnd == null ? "" : currentEnd);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Gia hạn hợp đồng").setView(end)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String newEnd = end.getText().toString().trim();
                    if (!isValidDate(newEnd)
                            || (currentEnd != null && newEnd.compareTo(currentEnd) <= 0)) {
                        Toast.makeText(this, "Ngày mới phải sau ngày hết hạn hiện tại.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    database.extendTenantContract(tenantId, newEnd);
                    showTenants();
                }).show();
    }

    private void showAddTenant() {
        Cursor rooms = database.invoiceRooms();
        java.util.ArrayList<Long> roomIds = new java.util.ArrayList<>();
        java.util.ArrayList<String> roomNames = new java.util.ArrayList<>();
        while (rooms.moveToNext()) {
            roomIds.add(rooms.getLong(0));
            roomNames.add(rooms.getString(1));
        }
        rooms.close();
        if (roomIds.isEmpty()) {
            Toast.makeText(this, "Hãy thêm phòng còn trống trước.", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = textField("Họ tên người thuê");
        form.addView(name);
        EditText phone = textField("Số điện thoại");
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        form.addView(phone);
        TextView genderLabel = new TextView(this);
        genderLabel.setText("Giới tính");
        genderLabel.setTextSize(14);
        genderLabel.setTextColor(0xFF626B78);
        form.addView(genderLabel);
        Spinner gender = new Spinner(this);
        String[] genderOptions = {"Nam", "Nữ"};
        gender.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, genderOptions));
        form.addView(gender);
        Spinner room = new Spinner(this);
        room.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roomNames));
        form.addView(room);
        EditText moveIn = textField("Ngày vào ở (yyyy-MM-dd)");
        form.addView(moveIn);
        EditText contractEnd = textField("Ngày hết hạn hợp đồng (yyyy-MM-dd)");
        form.addView(contractEnd);
        EditText deposit = new EditText(this);
        deposit.setHint("Tiền đặt cọc");
        deposit.setInputType(InputType.TYPE_CLASS_NUMBER);
        form.addView(deposit);
        Spinner residenceStatus = new Spinner(this);
        String[] residenceOptions = {"Chưa đăng ký cư trú", "Đã đăng ký cư trú"};
        residenceStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, residenceOptions));
        form.addView(residenceStatus);
        EditText residenceDate = textField("Ngày đăng ký (yyyy-MM-dd)");
        form.addView(residenceDate);
        residenceDate.setVisibility(android.view.View.GONE);
        residenceStatus.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                residenceDate.setVisibility(position == 1 ? android.view.View.VISIBLE : android.view.View.GONE);
                if (position == 1 && residenceDate.getText().length() == 0) {
                    residenceDate.setText(new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                            .format(new java.util.Date()));
                }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Thêm người thuê").setView(form)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tenantName = name.getText().toString().trim();
                    String startDate = moveIn.getText().toString().trim();
                    String endDate = contractEnd.getText().toString().trim();
                    if (tenantName.isEmpty() || !isValidDate(startDate)
                            || !isValidDate(endDate) || endDate.compareTo(startDate) < 0) {
                        Toast.makeText(this, "Nhập họ tên và ngày hợp đồng đúng dạng yyyy-MM-dd.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        long amount = deposit.getText().length() == 0 ? 0 : Long.parseLong(deposit.getText().toString());
                        boolean registered = residenceStatus.getSelectedItemPosition() == 1;
                        String registeredDate = residenceDate.getText().toString().trim();
                        if (registered && !isValidDate(registeredDate)) {
                            Toast.makeText(this, "Nhập ngày đăng ký theo dạng yyyy-MM-dd.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (amount < 0 || database.addTenant(tenantName, phone.getText().toString().trim(),
                                roomIds.get(room.getSelectedItemPosition()), startDate, endDate, amount,
                                registered, registeredDate,
                                genderOptions[gender.getSelectedItemPosition()]) == -1) {
                            Toast.makeText(this, "Không lưu được người thuê hoặc tiền cọc không hợp lệ.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Toast.makeText(this, "Đã thêm người thuê", Toast.LENGTH_SHORT).show();
                        showTenants();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Tiền cọc không hợp lệ.", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Hủy", null).show();
    }

    private EditText textField(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        return field;
    }

    private void showSettings() {
        content.removeAllViews();
        hideInvoiceFab();
        addTitle("Cài đặt giá dịch vụ");
        electricPrice = addField("Đơn giá điện (đồng/kWh)", "electric", 3500);
        waterPrice = addField("Đơn giá nước (đồng/m³)", "water", 15000);
        trashFee = addField("Phí rác mỗi tháng (đồng)", "trash", 20000);
        internetFee = addField("Phí internet mỗi tháng (đồng)", "internet", 50000);
        collectionDay = addField("Ngày nhắc thu tiền (1–28)", "collection_day", 5);
        contractNoticeDays = addField("Nhắc hợp đồng trước (số ngày)", "contract_notice_days", 10);
        residenceNoticeDays = addField("Nhắc cư trú sau (số ngày)", "residence_notice_days", 7);
        Cursor savedSettings = database.settings();
        if (savedSettings.moveToFirst()) {
            electricPrice.setText(String.valueOf(savedSettings.getInt(0)));
            waterPrice.setText(String.valueOf(savedSettings.getInt(1)));
            trashFee.setText(String.valueOf(savedSettings.getInt(2)));
            internetFee.setText(String.valueOf(savedSettings.getInt(3)));
            collectionDay.setText(String.valueOf(savedSettings.getInt(4)));
            contractNoticeDays.setText(String.valueOf(savedSettings.getInt(5)));
            residenceNoticeDays.setText(String.valueOf(savedSettings.getInt(6)));
        }
        savedSettings.close();
        addMessage("Bạn có thể tạo hoặc khôi phục bản sao lưu từ menu phía trên.");
        Button save = new Button(this);
        save.setText("Lưu cài đặt");
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(20);
        content.addView(save, params);
        save.setOnClickListener(v -> saveSettings());
    }

    private void showDataTools() {
        content.removeAllViews();
        hideInvoiceFab();
        addTitle("Sao lưu và khôi phục");
        addMessage("Bản sao lưu gồm phòng, người thuê, hóa đơn và cài đặt. Hãy lưu tệp ở nơi an toàn.");

        Button backup = new Button(this);
        backup.setText("Tạo bản sao lưu");
        content.addView(backup);
        backup.setOnClickListener(v -> {
            String name = "nha_tro_backup_"
                    + new java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
                    .format(new java.util.Date()) + ".db";
            createBackupLauncher.launch(name);
        });

        Button restore = new Button(this);
        restore.setText("Khôi phục từ tệp");
        content.addView(restore);
        restore.setOnClickListener(v -> restoreBackupLauncher.launch(new String[]{"*/*"}));
        addMessage("Khôi phục sẽ thay dữ liệu hiện tại bằng dữ liệu trong tệp sao lưu. App sẽ kiểm tra tệp trước khi áp dụng.");
    }

    private void exportBackup(Uri destination) {
        if (destination == null) return;
        File source = getDatabasePath("quan_ly_phong_tro.db");
        database.close();
        try {
            if (!source.isFile()) throw new IOException("Không tìm thấy cơ sở dữ liệu.");
            try (InputStream input = new FileInputStream(source);
                 OutputStream output = getContentResolver().openOutputStream(destination)) {
                if (output == null) throw new IOException("Không thể ghi vào vị trí đã chọn.");
                copyStream(input, output, 100L * 1024 * 1024);
            }
            Toast.makeText(this, "Đã tạo bản sao lưu.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Không tạo được bản sao lưu: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            database = new TroDatabase(this);
        }
    }

    private void confirmRestore(Uri source) {
        if (source == null) return;
        String fileName = source.getLastPathSegment();
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Khôi phục dữ liệu")
                .setMessage("Dữ liệu hiện tại sẽ được thay bằng bản sao lưu "
                        + (fileName == null ? "đã chọn" : fileName) + ". Tiếp tục?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Khôi phục", (dialog, which) -> restoreBackup(source))
                .show();
    }

    private void restoreBackup(Uri source) {
        File candidate = new File(getCacheDir(), "restore_candidate.db");
        File rollback = new File(getCacheDir(), "restore_rollback.db");
        File destination = getDatabasePath("quan_ly_phong_tro.db");
        boolean[] preserveRollback = {false};
        try {
            try (InputStream input = getContentResolver().openInputStream(source);
                 OutputStream output = new FileOutputStream(candidate)) {
                if (input == null) throw new IOException("Không đọc được tệp đã chọn.");
                copyStream(input, output, 100L * 1024 * 1024);
            }
            validateBackup(candidate);

            database.close();
            if (destination.isFile()) copyFile(destination, rollback);
            deleteDatabaseSidecars(destination);
            try {
                copyFile(candidate, destination);
                database = new TroDatabase(this);
                database.getWritableDatabase();
                if (rollback.exists()) rollback.delete();
                Toast.makeText(this, "Đã khôi phục dữ liệu. Hãy kiểm tra lại danh sách.", Toast.LENGTH_LONG).show();
                showDataTools();
            } catch (Exception restoreError) {
                database.close();
                deleteDatabaseSidecars(destination);
                try {
                    if (rollback.isFile()) copyFile(rollback, destination);
                    database = new TroDatabase(this);
                    database.getWritableDatabase();
                } catch (Exception recoveryError) {
                    preserveRollback[0] = true;
                    throw new IOException("Khôi phục lỗi; bản dữ liệu trước được giữ tạm trong vùng ứng dụng.", recoveryError);
                }
                throw restoreError;
            }
        } catch (Exception e) {
            Toast.makeText(this, "Không khôi phục được: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            candidate.delete();
            if (!preserveRollback[0]) rollback.delete();
        }
    }

    private void validateBackup(File file) throws IOException {
        SQLiteDatabase candidate;
        try {
            candidate = SQLiteDatabase.openDatabase(file.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
        } catch (android.database.sqlite.SQLiteException e) {
            throw new IOException("Tệp không phải cơ sở dữ liệu SQLite hợp lệ.", e);
        }
        try {
            if (candidate.getVersion() != 5) throw new IOException("Tệp sao lưu không tương thích với phiên bản dữ liệu này.");
            Cursor integrity = candidate.rawQuery("PRAGMA integrity_check", null);
            boolean isValid = integrity.moveToFirst() && "ok".equalsIgnoreCase(integrity.getString(0));
            integrity.close();
            if (!isValid) throw new IOException("Cơ sở dữ liệu trong tệp bị lỗi.");
            Cursor tables = candidate.rawQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' "
                            + "AND name IN ('rooms','tenants','invoices','app_settings','app_metadata')", null);
            boolean hasRequiredTables = tables.moveToFirst() && tables.getInt(0) == 5;
            tables.close();
            if (!hasRequiredTables) throw new IOException("Tệp không có đủ các bảng của ứng dụng.");
            Cursor foreignKeys = candidate.rawQuery("PRAGMA foreign_key_check", null);
            boolean hasBrokenReferences = foreignKeys.moveToFirst();
            foreignKeys.close();
            if (hasBrokenReferences) throw new IOException("Tệp có dữ liệu liên kết không hợp lệ.");
        } finally {
            candidate.close();
        }
    }

    private void copyFile(File source, File destination) throws IOException {
        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(destination)) {
            copyStream(input, output, 100L * 1024 * 1024);
        }
    }

    private void copyStream(InputStream input, OutputStream output, long maxBytes) throws IOException {
        byte[] buffer = new byte[16 * 1024];
        long copied = 0;
        int read;
        while ((read = input.read(buffer)) != -1) {
            copied += read;
            if (copied > maxBytes) throw new IOException("Tệp vượt quá giới hạn 100 MB.");
            output.write(buffer, 0, read);
        }
        output.flush();
    }

    private void deleteDatabaseSidecars(File databaseFile) {
        new File(databaseFile.getPath() + "-wal").delete();
        new File(databaseFile.getPath() + "-shm").delete();
        new File(databaseFile.getPath() + "-journal").delete();
    }

    private void addTitle(String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(25);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(0xFF20283A);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(16));
        content.addView(title);
    }

    private void addMessage(String text) {
        TextView message = new TextView(this);
        message.setText(text);
        message.setTextSize(16);
        message.setPadding(dp(8), dp(16), dp(8), dp(16));
        content.addView(message);
    }

    private void styleListCard(TextView card) {
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(0xFFFFFFFF);
        background.setCornerRadius(dp(22));
        card.setElevation(dp(3));
        card.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        content.addView(card, params);
    }

    private EditText addField(String label, String key, int defaultValue) {
        TextView caption = new TextView(this);
        caption.setText(label);
        caption.setTextSize(14);
        caption.setTextColor(0xFF616161);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        captionParams.topMargin = dp(8);
        content.addView(caption, captionParams);
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Nhập " + label.toLowerCase());
        input.setText(String.valueOf(getPreferences(MODE_PRIVATE).getInt(key, defaultValue)));
        content.addView(input);
        return input;
    }

    private void showEditRoom(long roomId, String currentName, long currentRent, String currentNote) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = textField("Tên phòng");
        name.setText(currentName);
        EditText rent = numericField("Giá thuê mỗi tháng", String.valueOf(currentRent));
        EditText note = textField("Ghi chú");
        note.setText(currentNote == null ? "" : currentNote);
        form.addView(name); form.addView(rent); form.addView(note);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Sửa phòng").setView(form)
                .setNegativeButton("Hủy", null)
                .setNeutralButton("Xóa phòng", (dialog, which) -> {
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Xóa phòng và hóa đơn")
                            .setMessage("Hóa đơn của phòng sẽ bị xóa vĩnh viễn. Tiếp tục?")
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Xóa", (confirm, confirmWhich) -> {
                                if (!database.deleteRoom(roomId)) {
                                    Toast.makeText(this, "Không thể xóa phòng còn hồ sơ người thuê.",
                                            Toast.LENGTH_LONG).show();
                                }
                                showRooms();
                            }).show();
                })
                .setPositiveButton("Lưu", (dialog, which) -> {
                    try {
                        String roomName = name.getText().toString().trim();
                        long amount = Long.parseLong(rent.getText().toString().trim());
                        if (roomName.isEmpty() || amount < 0
                                || !database.updateRoom(roomId, roomName, amount, note.getText().toString().trim())) {
                            Toast.makeText(this, "Không lưu được thay đổi phòng.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        showRooms();
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Giá thuê không hợp lệ.", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showAddRoom() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = new EditText(this);
        name.setHint("Tên phòng");
        name.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        name.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
        form.addView(name);
        EditText rent = new EditText(this);
        rent.setHint("Giá thuê mỗi tháng");
        rent.setInputType(InputType.TYPE_CLASS_NUMBER);
        form.addView(rent);
        EditText note = new EditText(this);
        note.setHint("Ghi chú (không bắt buộc)");
        note.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        form.addView(note);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Thêm phòng").setView(form)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String roomName = name.getText().toString().trim();
                    String rentText = rent.getText().toString().trim();
                    if (roomName.isEmpty() || rentText.isEmpty()) {
                        Toast.makeText(this, "Vui lòng nhập tên phòng và giá thuê", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        long amount = Long.parseLong(rentText);
                        if (amount < 0 || database.addRoom(roomName, amount, note.getText().toString().trim()) == -1) {
                            Toast.makeText(this, "Không lưu được. Kiểm tra tên phòng hoặc giá thuê.", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Đã thêm phòng", Toast.LENGTH_SHORT).show();
                            showRooms();
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Giá thuê không hợp lệ", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Hủy", null).show();
    }

    private void saveSettings() {
        EditText[] fields = {electricPrice, waterPrice, trashFee, internetFee, collectionDay,
                contractNoticeDays, residenceNoticeDays};
        int[] values = new int[fields.length];
        for (int i = 0; i < fields.length; i++) {
            String text = fields[i].getText().toString().trim();
            if (text.isEmpty()) {
                fields[i].setError("Nhập giá trị");
                fields[i].requestFocus();
                return;
            }
            try {
                values[i] = Integer.parseInt(text);
            } catch (NumberFormatException e) {
                fields[i].setError("Giá trị không hợp lệ");
                fields[i].requestFocus();
                return;
            }
            if (values[i] < 0 || (i == 4 && (values[i] < 1 || values[i] > 28))) {
                fields[i].setError(i == 4 ? "Ngày thu tiền phải từ 1 đến 28" : "Giá trị không được âm");
                fields[i].requestFocus();
                return;
            }
        }
        getPreferences(MODE_PRIVATE).edit().putInt("electric", values[0]).putInt("water", values[1])
                .putInt("trash", values[2]).putInt("internet", values[3])
                .putInt("collection_day", values[4])
                .putInt("contract_notice_days", values[5])
                .putInt("residence_notice_days", values[6]).apply();
        database.saveSettings(values[0], values[1], values[2], values[3], values[4], values[5], values[6]);
        Toast.makeText(this, "Đã lưu cài đặt", Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
