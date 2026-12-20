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
    private String tenantStatusFilter = "Tất cả";
    private String invoiceRoomFilter = "Tất cả";
    private String invoiceMonthFilter = "Tất cả";
    private String invoiceStatusFilter = "Tất cả";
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
        root.setBackgroundColor(0xFFE0F2F1);
        setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(0xFFFFFFFF);
        Button menuButton = new Button(this);
        menuButton.setText("☰");
        menuButton.setTextSize(24);
        menuButton.setContentDescription("Mở menu");
        toolbar.addView(menuButton, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView toolbarTitle = new TextView(this);
        toolbarTitle.setText("Quản lý nhà trọ");
        toolbarTitle.setTextSize(20);
        toolbarTitle.setTextColor(0xFF00796B);
        toolbar.addView(toolbarTitle);
        root.addView(toolbar);
        menuButton.setOnClickListener(v -> showNavigationMenu(menuButton));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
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
        addTitle("Tổng quan");
        java.util.Calendar now = java.util.Calendar.getInstance();
        TextView monthLabel = new TextView(this);
        monthLabel.setText("Tháng " + (now.get(java.util.Calendar.MONTH) + 1)
                + "/" + now.get(java.util.Calendar.YEAR));
        monthLabel.setTextSize(14);
        monthLabel.setTextColor(0xFF616161);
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
        background.setCornerRadius(dp(14));
        card.setBackground(background);
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(13);
        label.setTextColor(0xFF616161);
        TextView amount = new TextView(this);
        amount.setText(value);
        amount.setTextSize(19);
        amount.setTypeface(null, android.graphics.Typeface.BOLD);
        amount.setTextColor(0xFF004D40);
        LinearLayout.LayoutParams amountParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        amountParams.topMargin = dp(4);
        card.addView(label);
        card.addView(amount, amountParams);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                0, dp(78), 1);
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
        alert.setText("⚠  " + expiring + " hợp đồng sắp hết hạn · "
                + unregistered + " người chưa đăng ký cư trú     Xem");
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
        heading.setTextSize(17);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setTextColor(0xFF00796B);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(4), dp(20), 0, dp(4));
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
    }

    private void addDashboardCell(LinearLayout row, String title, String subtitle, Runnable action) {
        Button cell = new Button(this);
        cell.setText(title + "\n" + subtitle);
        cell.setAllCaps(false);
        cell.setMinHeight(dp(78));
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

    private String formatMoney(long value) {
        return String.format(java.util.Locale.getDefault(), "%,d đ", value);
    }

    private void showRooms() {
        content.removeAllViews();
        selectBottomTab(TAB_ROOMS);
        addTitle("Quản lý phòng");
        Spinner filter = new Spinner(this);
        String[] filters = {"Tất cả", "Trống", "Đang thuê"};
        filter.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, filters));
        filter.setSelection(java.util.Arrays.asList(filters).indexOf(roomFilter));
        content.addView(filter);
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String selected = filters[position];
                if (!selected.equals(roomFilter)) { roomFilter = selected; showRooms(); }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        EditText search = textField("Tìm phòng theo tên");
        search.setText(roomSearch);
        content.addView(search);
        Button searchButton = new Button(this);
        searchButton.setText("Tìm kiếm");
        content.addView(searchButton);
        searchButton.setOnClickListener(v -> {
            roomSearch = search.getText().toString().trim();
            showRooms();
        });
        Button add = new Button(this);
        add.setText("Thêm phòng");
        content.addView(add);
        add.setOnClickListener(v -> showAddRoom());

        Cursor cursor = database.rooms(roomFilter, roomSearch);
        boolean hasRooms = false;
        while (cursor.moveToNext()) {
            hasRooms = true;
            TextView row = new TextView(this);
            row.setText(cursor.getString(1) + " — " + String.format(java.util.Locale.getDefault(), "%,d", cursor.getLong(2))
                    + " đ\n" + (cursor.getInt(4) == 1 ? "Đang thuê" : "Còn trống")
                    + (cursor.getString(3) == null || cursor.getString(3).isEmpty() ? "" : "\n" + cursor.getString(3)));
            row.setTextSize(16);
        row.setTextColor(cursor.getInt(4) == 1 ? 0xFF2E7D32 : 0xFF1565C0);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            styleListCard(row);
            long roomId = cursor.getLong(0);
            String roomName = cursor.getString(1);
            long roomRent = cursor.getLong(2);
            String roomNote = cursor.getString(3);
            row.setOnClickListener(v -> showRoomDetails(roomId));
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            Button editRoom = new Button(this);
            editRoom.setText("Sửa phòng");
            Button deleteRoom = new Button(this);
            deleteRoom.setText("Xóa phòng");
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            actionParams.setMargins(dp(4), 0, dp(4), 0);
            actions.addView(editRoom, actionParams);
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            deleteParams.setMargins(dp(4), 0, dp(4), 0);
            actions.addView(deleteRoom, deleteParams);
            LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            actionsParams.topMargin = dp(2);
            content.addView(actions, actionsParams);
            editRoom.setOnClickListener(v -> showEditRoom(roomId, roomName, roomRent, roomNote));
            deleteRoom.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Xóa phòng")
                    .setMessage("Xóa phòng sẽ xóa cả hóa đơn của phòng. Phòng có hồ sơ người thuê sẽ được giữ lại.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xóa", (dialog, which) -> {
                        if (!database.deleteRoom(roomId)) {
                            Toast.makeText(this, "Không thể xóa phòng còn hồ sơ người thuê.", Toast.LENGTH_LONG).show();
                        }
                        showRooms();
                    }).show());
        }
        cursor.close();
        if (!hasRooms) addMessage("Chưa có phòng. Nhấn “Thêm phòng” để bắt đầu.");
    }

    private void showRoomDetails(long roomId) {
        content.removeAllViews();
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
            invoiceMonthFilter = "Tất cả";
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
        addTitle("Lịch sử hóa đơn");
        java.util.ArrayList<String> roomOptions = new java.util.ArrayList<>();
        roomOptions.add("Tất cả");
        Cursor roomsForFilter = database.invoiceRooms();
        while (roomsForFilter.moveToNext()) roomOptions.add(roomsForFilter.getString(1));
        roomsForFilter.close();
        Spinner roomFilterSpinner = new Spinner(this);
        roomFilterSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roomOptions));
        roomFilterSpinner.setSelection(Math.max(0, roomOptions.indexOf(invoiceRoomFilter)));
        content.addView(roomFilterSpinner);
        String[] months = {"Tất cả","1","2","3","4","5","6","7","8","9","10","11","12"};
        Spinner monthFilterSpinner = new Spinner(this);
        monthFilterSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, months));
        monthFilterSpinner.setSelection(java.util.Arrays.asList(months).indexOf(invoiceMonthFilter));
        content.addView(monthFilterSpinner);
        String[] statuses = {"Tất cả","Chưa thu","Đã thu"};
        Spinner statusFilterSpinner = new Spinner(this);
        statusFilterSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, statuses));
        statusFilterSpinner.setSelection(java.util.Arrays.asList(statuses).indexOf(invoiceStatusFilter));
        content.addView(statusFilterSpinner);
        android.widget.AdapterView.OnItemSelectedListener filterListener = new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String roomValue = roomOptions.get(roomFilterSpinner.getSelectedItemPosition());
                String monthValue = months[monthFilterSpinner.getSelectedItemPosition()];
                String statusValue = statuses[statusFilterSpinner.getSelectedItemPosition()];
                if (!roomValue.equals(invoiceRoomFilter) || !monthValue.equals(invoiceMonthFilter)
                        || !statusValue.equals(invoiceStatusFilter)) {
                    invoiceRoomFilter = roomValue; invoiceMonthFilter = monthValue; invoiceStatusFilter = statusValue;
                    showInvoices();
                }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        };
        roomFilterSpinner.setOnItemSelectedListener(filterListener);
        monthFilterSpinner.setOnItemSelectedListener(filterListener);
        statusFilterSpinner.setOnItemSelectedListener(filterListener);
        Button create = new Button(this);
        create.setText("Lập hóa đơn tháng");
        content.addView(create);
        create.setOnClickListener(v -> showCreateInvoice());

        Cursor cursor = database.invoices(invoiceRoomFilter, invoiceMonthFilter, invoiceStatusFilter);
        boolean found = false;
        while (cursor.moveToNext()) {
            found = true;
            long invoiceId = cursor.getLong(0);
            int invoiceMonth = cursor.getInt(2);
            int invoiceYear = cursor.getInt(3);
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
            long invoiceTotal = cursor.getLong(6);
            String costDetails = invoiceRent > 0
                    ? "\nTiền phòng: " + formatMoney(invoiceRent)
                    + "\nTiền điện: " + formatMoney((invoiceElectricityNew-invoiceElectricityOld)*invoiceElectricityRate)
                    + "\nTiền nước: " + formatMoney((invoiceWaterNew-invoiceWaterOld)*invoiceWaterRate)
                    + "\nPhí rác/internet/khác: " + formatMoney(invoiceTrash+invoiceInternet+invoiceOther)
                    : "\\nChi tiết giá chưa được lưu cho hóa đơn cũ";
            TextView row = new TextView(this);
            row.setText(cursor.getString(1) + " — " + cursor.getInt(2) + "/" + cursor.getInt(3)
                    + "\nĐiện: " + invoiceElectricityOld + " → " + invoiceElectricityNew + " kWh"
                    + "\nNước: " + invoiceWaterOld + " → " + invoiceWaterNew + " m³"
                    + costDetails
                    + "\nTổng: " + formatMoney(invoiceTotal)
                    + "\nTrạng thái: " + (cursor.getInt(7) == 1 ? "Đã thu" + (paidDate == null ? "" : " ngày " + paidDate) : "Chưa thu"));
            row.setTextSize(16);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            styleListCard(row);
            row.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Hóa đơn " + invoiceMonth + "/" + invoiceYear)
                    .setMessage(row.getText())
                    .setPositiveButton("Đóng", null)
                    .show());
            Button share = new Button(this);
            share.setText("Chia sẻ hóa đơn");
            content.addView(share);
            String shareText = "HÓA ĐƠN TIỀN PHÒNG\nPhòng: " + cursor.getString(1)
                    + "\nKỳ: " + cursor.getInt(2) + "/" + cursor.getInt(3)
                    + "\nĐiện: " + invoiceElectricityOld + " → " + invoiceElectricityNew + " kWh"
                    + "\nNước: " + invoiceWaterOld + " → " + invoiceWaterNew + " m³"
                    + costDetails
                    + "\nTổng tiền: " + formatMoney(invoiceTotal)
                    + "\nTrạng thái: " + (cursor.getInt(7) == 1
                    ? "Đã thu" + (paidDate == null ? "" : " ngày " + paidDate) : "Chưa thu");
            share.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                intent.setType("text/plain");
                intent.putExtra(android.content.Intent.EXTRA_TEXT, shareText);
                startActivity(android.content.Intent.createChooser(intent, "Chia sẻ hóa đơn"));
            });
            if (cursor.getInt(7) == 0) {
                Button paid = new Button(this);
                paid.setText("Đánh dấu đã thu");
                content.addView(paid);
                paid.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Xác nhận thu tiền")
                        .setMessage("Đánh dấu hóa đơn là đã thu hôm nay?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Đã thu", (dialog, which) -> {
                            database.markInvoicePaid(invoiceId);
                            showInvoices();
                        }).show());
                if (database.isLatestUnpaidInvoice(invoiceId)) {
                    Button edit = new Button(this);
                    edit.setText("Sửa hóa đơn");
                    content.addView(edit);
                    edit.setOnClickListener(v -> showEditInvoice(invoiceId, invoiceElectricityOld,
                            invoiceElectricityNew, invoiceWaterOld, invoiceWaterNew, invoiceOther,
                            invoiceRent, invoiceElectricityRate, invoiceWaterRate, invoiceTrash, invoiceInternet));
                    Button delete = new Button(this);
                    delete.setText("Xóa hóa đơn");
                    content.addView(delete);
                    delete.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Xóa hóa đơn")
                            .setMessage("Chỉ xóa hóa đơn chưa thu mới nhất của phòng.")
                            .setNegativeButton("Hủy", null)
                            .setPositiveButton("Xóa", (dialog, which) -> {
                                database.deleteInvoice(invoiceId);
                                showInvoices();
                            }).show());
                }
            } else {
                Button undoPaid = new Button(this);
                undoPaid.setText("Hủy thu tiền");
                content.addView(undoPaid);
                undoPaid.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Hủy ghi nhận thu tiền")
                        .setMessage("Đưa hóa đơn về trạng thái chưa thu?")
                        .setNegativeButton("Giữ nguyên", null)
                        .setPositiveButton("Hủy thu", (dialog, which) -> {
                            database.unmarkInvoicePaid(invoiceId);
                            showInvoices();
                        }).show());
            }
        }
        cursor.close();
        if (!found) addMessage("Chưa có hóa đơn.");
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
                                + "\\nTiền điện: " + formatMoney(electricityCost)
                                + "\\nTiền nước: " + formatMoney(waterCost)
                                + "\\nPhí rác: " + formatMoney(trash)
                                + "\\nPhí internet: " + formatMoney(internet)
                                + "\\nPhí khác: " + formatMoney(extra)
                                + "\\nTổng tiền: " + formatMoney(total);
                        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Xác nhận hóa đơn")
                                .setMessage(summary).setNegativeButton("Quay lại", null)
                                .setPositiveButton("Lưu", (confirm, confirmWhich) -> {
                                    long result = database.addInvoice(roomIds.get(room.getSelectedItemPosition()),
                                            invoiceMonth, invoiceYear, eOld, eNew, wOld, wNew, rent,
                                            electricRate, waterRate, trash, internet, extra, total);
                                    if (result == -1) {
                                        invoiceRoomFilter = roomNames.get(room.getSelectedItemPosition());
                                        invoiceMonthFilter = String.valueOf(invoiceMonth);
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
        addTitle("Quản lý người thuê");
        Spinner statusFilter = new Spinner(this);
        String[] tenantFilters = {"Tất cả", "Đang ở", "Đã trả phòng"};
        statusFilter.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, tenantFilters));
        statusFilter.setSelection(java.util.Arrays.asList(tenantFilters).indexOf(tenantStatusFilter));
        content.addView(statusFilter);
        statusFilter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String selected = tenantFilters[position];
                if (!selected.equals(tenantStatusFilter)) { tenantStatusFilter = selected; showTenants(); }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        if (tenantFilterIds != null) {
            Button clearFilter = new Button(this);
            clearFilter.setText("Bỏ lọc cảnh báo");
            content.addView(clearFilter);
            clearFilter.setOnClickListener(v -> { tenantFilterIds = null; showTenants(); });
        }
        int contractDays = reminderSetting(5, 10);
        int residenceDays = reminderSetting(6, 7);
        Cursor alertCounts = database.tenantAlertCounts(contractDays, residenceDays);
        int expiring = 0, residenceAlerts = 0;
        if (alertCounts.moveToFirst()) {
            expiring = alertCounts.isNull(0) ? 0 : alertCounts.getInt(0);
            residenceAlerts = alertCounts.isNull(1) ? 0 : alertCounts.getInt(1);
        }
        alertCounts.close();
        if (expiring + residenceAlerts > 0) {
            Button alert = new Button(this);
            alert.setAllCaps(false);
            alert.setText(expiring + " hợp đồng sắp hết hạn, " + residenceAlerts + " người chưa đăng ký cư trú");
            content.addView(alert);
            alert.setOnClickListener(v -> {
                tenantFilterIds = new java.util.HashSet<>();
                Cursor matches = database.tenantsNeedingAttention(contractDays, residenceDays);
                while (matches.moveToNext()) tenantFilterIds.add(matches.getLong(0));
                matches.close();
                showTenants();
            });
        }
        Button add = new Button(this);
        add.setText("Thêm người thuê");
        content.addView(add);
        add.setOnClickListener(v -> showAddTenant());
        Cursor cursor = database.tenants(tenantStatusFilter);
        boolean found = false;
        while (cursor.moveToNext()) {
            long tenantId = cursor.getLong(9);
            if (tenantFilterIds != null && !tenantFilterIds.contains(tenantId)) continue;
            found = true;
            TextView row = new TextView(this);
            row.setText(cursor.getString(0) + "\n" + cursor.getString(2)
                    + "\nĐiện thoại: " + (cursor.getString(1) == null ? "" : cursor.getString(1))
                    + "\nHợp đồng đến: " + cursor.getString(4)
                    + (cursor.getInt(6) == 1 && !contractAlertLabel(cursor.getString(4)).isEmpty() ? "\n" + contractAlertLabel(cursor.getString(4)) : "")
                    + "\nTiền cọc: " + formatMoney(cursor.getLong(5))
                    + "\nTrạng thái thuê: " + (cursor.getInt(6) == 1 ? "Đang thuê" : "Đã trả phòng")
                    + "\nCư trú: " + (cursor.getInt(7) == 1 ? "Đã đăng ký" : "Chưa đăng ký")
                    + (cursor.getString(8) != null ? "\nNgày đăng ký: " + cursor.getString(8) : "")
                    + (cursor.getInt(6) == 1 && cursor.getInt(7) == 0 && !residenceAlertLabel(cursor.getString(3)).isEmpty() ? "\n" + residenceAlertLabel(cursor.getString(3)) : ""));
            row.setTextSize(16);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            styleListCard(row);
            long tenantDeposit = cursor.getLong(5);
            long tenantRoomId = cursor.getLong(10);
            String tenantName = cursor.getString(0);
            String tenantPhone = cursor.getString(1);
            String tenantContractEnd = cursor.getString(4);
            Button editTenant = new Button(this);
            editTenant.setText("Sửa hồ sơ");
            content.addView(editTenant);
            editTenant.setOnClickListener(v -> showEditTenant(tenantId, tenantName, tenantPhone,
                    tenantContractEnd, tenantDeposit));
            if (cursor.getInt(6) == 1) {
                if (cursor.getInt(7) == 0) {
                    Button residence = new Button(this);
                    residence.setText("Đánh dấu đã đăng ký cư trú");
                    content.addView(residence);
                    residence.setOnClickListener(v -> showRegisterResidence(tenantId));
                }
                Button extend = new Button(this);
                extend.setText("Gia hạn hợp đồng");
                content.addView(extend);
                extend.setOnClickListener(v -> showExtendContract(tenantId, tenantContractEnd));
            }
            if (cursor.getInt(6) == 1) {
                Button checkout = new Button(this);
                checkout.setText("Trả phòng");
                content.addView(checkout);
                checkout.setOnClickListener(v -> {
                    long depositAmount = tenantDeposit;
                    boolean unpaid = database.hasUnpaidInvoices(tenantRoomId);
                    String message = "Tiền cọc cần hoàn lại: " + formatMoney(depositAmount)
                            + (unpaid ? "\nCảnh báo: phòng còn hóa đơn chưa thu." : "");
                    new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Xác nhận trả phòng")
                            .setMessage(message).setNegativeButton("Hủy", null)
                            .setPositiveButton("Xác nhận", (dialog, which) -> {
                                database.checkoutTenant(tenantId);
                                showTenants();
                            }).show();
                });
            } else {
                Button delete = new Button(this);
                delete.setText("Xóa người thuê");
                content.addView(delete);
                delete.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Xóa hồ sơ người thuê")
                        .setMessage("Hóa đơn của phòng vẫn được giữ lại.")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (dialog, which) -> {
                            database.deleteTenant(tenantId);
                            showTenants();
                        }).show());
            }
        }
        if (tenantFilterIds != null && !found) {
            addMessage("Không có người thuê phù hợp với cảnh báo.");
        }
        cursor.close();
        if (!found) addMessage("Chưa có người thuê.");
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
                                String currentEnd, long currentDeposit) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = textField("Họ tên");
        name.setText(currentName);
        EditText phone = textField("Số điện thoại");
        phone.setText(currentPhone == null ? "" : currentPhone);
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        EditText end = textField("Ngày hết hạn hợp đồng (yyyy-MM-dd)");
        end.setText(currentEnd == null ? "" : currentEnd);
        EditText deposit = numericField("Tiền đặt cọc", String.valueOf(currentDeposit));
        form.addView(name); form.addView(phone); form.addView(end); form.addView(deposit);
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Sửa hồ sơ người thuê")
                .setView(form).setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tenantName = name.getText().toString().trim();
                    String contractEnd = end.getText().toString().trim();
                    try {
                        long amount = Long.parseLong(deposit.getText().toString().trim());
                        if (tenantName.isEmpty() || !isValidDate(contractEnd)
                                || amount < 0 || !database.updateTenant(tenantId, tenantName,
                                phone.getText().toString().trim(), contractEnd, amount)) {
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
                                registered, registeredDate) == -1) {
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
        title.setTextSize(24);
        title.setTextColor(0xFF00796B);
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
        background.setCornerRadius(dp(14));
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
