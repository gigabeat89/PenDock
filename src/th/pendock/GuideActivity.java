package th.pendock;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Bilingual (Thai / English) in-app usage guide covering all PenDock features. */
public class GuideActivity extends Activity {
    private Appearance.Palette colors;
    private boolean thai;
    private TextView headerTitle;
    private TextView thButton;
    private TextView enButton;
    private LinearLayout body;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Appearance.localize(base));
    }

    @Override protected void onCreate(Bundle state) {
        setTheme(Appearance.isDark(this) ? R.style.AppThemeDark : R.style.AppTheme);
        super.onCreate(state);
        colors = Ui.colors(this);
        boolean defaultThai = getIntent() != null && getIntent().hasExtra("guide_thai")
                ? getIntent().getBooleanExtra("guide_thai", "th".equals(Appearance.language(this)))
                : "th".equals(Appearance.language(this));
        thai = state != null ? state.getBoolean("guide_thai", defaultThai) : defaultThai;
        getWindow().setStatusBarColor(colors.background);
        getWindow().setNavigationBarColor(colors.background);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(colors.background);
        FrameLayout shell = new FrameLayout(this);
        scroll.addView(shell, new ScrollView.LayoutParams(-1, -2));

        LinearLayout page = Ui.column(this);
        int width = Math.min(getResources().getConfiguration().screenWidthDp, 820);
        shell.addView(page, new FrameLayout.LayoutParams(Ui.dp(this, width), -2, Gravity.CENTER_HORIZONTAL));
        int padding = dp(18);
        page.setPadding(padding, padding, padding, padding * 2);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        int touch = dp(48);
        header.addView(Ui.iconAction(this, R.drawable.ic_back, R.string.back, this::finish),
                new LinearLayout.LayoutParams(touch, touch));
        headerTitle = Ui.text(this, "", 22, colors.text, true);
        headerTitle.setPadding(dp(12), 0, dp(8), 0);
        headerTitle.setAccessibilityHeading(true);
        header.addView(headerTitle, new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(languageToggle(), new LinearLayout.LayoutParams(-2, -2));
        page.addView(header, new LinearLayout.LayoutParams(-1, -2));

        body = Ui.column(this);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(-1, -2);
        bodyParams.topMargin = dp(14);
        page.addView(body, bodyParams);

        renderGuide();
        setContentView(scroll);
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("guide_thai", thai);
    }

    private LinearLayout languageToggle() {
        LinearLayout group = new LinearLayout(this);
        group.setGravity(Gravity.CENTER_VERTICAL);
        group.setPadding(dp(3), dp(3), dp(3), dp(3));
        group.setBackground(Ui.border(this, colors.rail, 12, colors.border));

        thButton = langPill("ไทย", () -> setThai(true));
        enButton = langPill("EN", () -> setThai(false));
        group.addView(thButton, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams enParams = new LinearLayout.LayoutParams(-2, -2);
        enParams.setMarginStart(dp(4));
        group.addView(enButton, enParams);
        return group;
    }

    private TextView langPill(String text, Runnable onClick) {
        TextView pill = Ui.text(this, text, 13, colors.text, true);
        pill.setGravity(Gravity.CENTER);
        pill.setMinWidth(dp(50));
        pill.setMinHeight(dp(36));
        pill.setPadding(dp(12), dp(6), dp(12), dp(6));
        pill.setFocusable(true);
        pill.setOnClickListener(view -> onClick.run());
        return pill;
    }

    private void setThai(boolean useThai) {
        if (thai == useThai) return;
        thai = useThai;
        renderGuide();
    }

    private void updateToggleStyle() {
        applyPillStyle(thButton, thai);
        applyPillStyle(enButton, !thai);
    }

    private void applyPillStyle(TextView pill, boolean active) {
        pill.setBackground(Ui.pressable(this,
                active ? colors.accentWash : android.graphics.Color.TRANSPARENT, 9,
                active ? colors.accent : android.graphics.Color.TRANSPARENT));
        pill.setTextColor(active ? colors.accent : colors.muted);
        pill.setSelected(active);
    }

    private void renderGuide() {
        updateToggleStyle();
        headerTitle.setText(t("คู่มือการใช้งาน", "User Guide"));
        body.removeAllViews();

        // Intro hero banner
        LinearLayout intro = card();
        intro.addView(Ui.text(this,
                t("ยินดีต้อนรับสู่ PenDock", "Welcome to PenDock"),
                18, colors.text, true));
        addTop(intro, Ui.text(this,
                t("แตะด้านข้าง M-Pencil สองครั้งเพื่อเปิดเมนูลัด ตัวอย่างด้านล่างเป็นวงเมนูที่เปิดใกล้ปลายปากกา หากอยากให้เมนูเปิดที่มุมขวาบน ให้เลือกแผงด่วน",
                        "Double-tap the side of M-Pencil to open your shortcuts. The example below shows Ring near the pen tip. Choose Quick Panel to open the menu at the top right."),
                14, colors.muted, false), 6);
        PenDoubleTapDemoView demo = new PenDoubleTapDemoView(this, thai);
        LinearLayout.LayoutParams demoParams = new LinearLayout.LayoutParams(-1, dp(164));
        demoParams.topMargin = dp(12);
        intro.addView(demo, demoParams);
        TextView startTourBtn = Ui.action(this,
                t("เริ่มทัวร์แนะนำบนหน้าจอ (GUI)", "Start interactive GUI tour"), true, () -> {
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    intent.putExtra(MainActivity.EXTRA_START_TOUR, true);
                    intent.putExtra(MainActivity.EXTRA_TOUR_THAI, thai);
                    startActivity(intent);
                    finish();
                });
        addTop(intro, startTourBtn, 12);
        addTop(body, intro, 0);

        // Section 1: Quick start
        LinearLayout quick = card();
        quick.addView(sectionHeading(t("1. เริ่มต้นใช้งานใน 3 ขั้นตอน", "1. Quick Start in 3 Steps")));
        addDividerRow(quick, stepRow("1",
                t("เปิดสิทธิ์ที่จำเป็น", "Grant permissions"),
                t("เปิดสิทธิ์ แสดงทับแอพอื่น (Display over other apps) และเปิดบริการ Accessibility ในหมวด Permissions ตามเครื่องมือที่ต้องการใช้",
                        "Enable Display over other apps and turn on the Accessibility services under Permissions for the tools you use.")));
        addDividerRow(quick, stepRow("2",
                t("เลือกแอพและเครื่องมือ", "Choose apps and tools"),
                t("แตะเพิ่มแอพเพื่อเลือกทางลัดรวมกันได้สูงสุด 10 รายการ กดค้างที่แถวแล้วลากเพื่อจัดลำดับ ตัวอย่างเมนูจะเปลี่ยนทันที ทุกแบบใช้รายการและลำดับเดียวกัน",
                        "Tap Add app to choose up to 10 shortcuts. Press and hold a row, then drag to reorder it. The preview updates as you drag. All layouts share this list and order.")));
        addDividerRow(quick, stepRow("3",
                t("เปิดเมนูและเลือกทางลัด", "Open the menu and choose a shortcut"),
                t("เปิด PenDock ด้วยปุ่มเปิดปิดหรือจากการตั้งค่าด่วน ถือ M-Pencil ใกล้จอแล้วแตะด้านข้างปากกาสองครั้ง แตะทางลัดเพื่อใช้งาน แตะนอกเมนูหรือแตะด้านข้างปากกาสองครั้งอีกครั้งเพื่อปิด",
                        "Enable PenDock with the power button or Quick Settings. Hold M-Pencil near the screen and double-tap its side. Tap a shortcut to run it. Tap outside the menu or double-tap the pen again to close it.")));
        addTop(body, quick, 14);

        // Section 2: Layouts and shared controls
        LinearLayout menu = card();
        menu.addView(sectionHeading(t("2. เลือกและปรับแต่งเมนู", "2. Choose and customize a menu")));
        addDividerRow(menu, iconRow(R.drawable.ic_menu_ring,
                t("วงเมนู", "Ring"),
                t("เมื่อแตะด้านข้างปากกาสองครั้ง วงเมนูจะเปิดใกล้ปลายปากกา จ่อเหนือไอคอนเพื่อดูชื่อ หรือจ่อกลางวงเพื่อดูแบตเตอรี่ปากกา เลือกได้ 7 แบบ โดย Prism จะแสดงแบตเตอรี่กลางวงตลอดเวลา",
                        "Double-tap the side of the pen to open Ring near the tip. Hover over an icon for its name or over the center for the pen battery level. Choose from seven designs. Prism keeps the battery level visible in the center.")));
        addDividerRow(menu, iconRow(R.drawable.ic_appearance,
                t("แผงด่วน", "Quick Panel"),
                t("เลือกแผงด่วนเพื่อเปิดเมนูที่มุมขวาบน แบบตารางแสดงกลุ่มแรกเป็นไอคอน แล้วเรียงกลุ่มที่เหลือไว้ด้านล่าง แบบรายการเรียงจากบนลงล่าง ทั้งสองแบบแสดงแบตเตอรี่ปากกาเมื่อมีข้อมูล ส่วนแถบลัดเริ่มจากข้างปุ่มปิดแล้วเรียงไปทางซ้าย จ่อเหนือไอคอนเพื่อดูชื่อ ส่วน Sidecar เป็นแถบแนวตั้งด้านขวา จ่อหรือแตะค้างเพื่อดูตัวเลือกด้านซ้าย แตะครั้งเดียวเพื่อเปิดทันที",
                        "Quick Panel opens at the top right. Grid shows the first section as tiles and the rest in rows below. List runs from top to bottom. Both show the pen battery level when available. Bar starts next to Close and runs to the left. Hover over an icon to see its name. Sidecar runs down the right edge. Hover or hold for options on the left, or tap to launch immediately.")));
        addDividerRow(menu, iconRow(R.drawable.ic_menu_edit,
                t("แบ่งกลุ่มทางลัด", "Group shortcuts"),
                t("เมื่อมีทางลัดอย่างน้อย 2 รายการ เลือกแผงด่วน แล้วแตะแบ่งกลุ่มในส่วนรายการในเมนู แตะรายการที่ต้องการให้เริ่มกลุ่มใหม่ แตะซ้ำเพื่อเอาเส้นคั่นออก แต่ละรูปแบบจะจำตำแหน่งเส้นคั่นแยกกัน",
                        "With at least two shortcuts, choose Quick Panel and tap Sections under Menu items. Tap a shortcut to start a section, or tap it again to remove the divider. Each layout saves its own dividers.")));
        addDividerRow(menu, iconRow(R.drawable.ic_drag_handle,
                t("จัดลำดับทางลัดใน PenDock", "Reorder shortcuts in PenDock"),
                t("ที่หน้าหลักของ PenDock ในส่วนรายการในเมนู กดค้างที่แถวแล้วลากขึ้นหรือลง ลำดับใหม่จะใช้กับทั้งวงเมนูและแผงด่วน เส้นแบ่งกลุ่มจะอยู่ที่ตำแหน่งเดิม",
                        "Under Menu items on the PenDock home screen, press and hold a row and drag it up or down. Ring and Quick Panel share the new order. Section dividers stay in place.")));
        addDividerRow(menu, iconRow(R.drawable.ic_appearance,
                t("ขนาด สี และพื้นหลัง", "Size, color, and background"),
                t("ในรูปลักษณ์เมนู ปรับขนาดได้ 70%–135% และเลือกสีแยกแต่ละแบบ เลือกสีเดียวให้ทุกเครื่องมือหรือแตะค่าเริ่มต้นเพื่อใช้สีประจำเครื่องมือ ไอคอนแอพยังคงสีเดิม ธีมเมนู การหรี่แสง และการเบลอใช้ร่วมกันทุกแบบ",
                        "Under Menu appearance, each layout saves its own size (70%–135%) and color. Pick one hue for all tools or tap Default to restore their individual colors. App icons stay unchanged. Menu theme, dimming, and blur apply to all layouts.")));
        addDividerRow(menu, iconRow(R.drawable.ic_status_tap,
                t("แตะแถบสถานะสองครั้ง", "Double-tap the status bar"),
                t("เปิด PenDock และสิทธิ์แสดงทับแอพอื่น จากนั้นเปิด PenDock · สถานะหน้าต่าง ในการช่วยเหลือพิเศษ ที่หน้าหลักในส่วนการใช้ปากกา เปิดการแตะแถบสถานะสองครั้ง แล้วเลือกปากกา นิ้ว หรือทั้งคู่ แตะสองครั้งบนแถบสถานะที่ระยะประมาณหนึ่งในสี่ของจอจากขอบซ้ายหรือขวาเพื่อเปิดเมนู ทำซ้ำเพื่อปิด ถ้าแอพซ่อนแถบสถานะ ให้ปัดลงจากขอบบนก่อน",
                        "Turn on PenDock, allow display over other apps, and enable PenDock · Window status in Accessibility. Under Pen controls, enable status bar double-tap and choose Pen, Finger, or Both. Double-tap the status bar about a quarter of the way in from either side to open the menu. Repeat to close. If the status bar is hidden, swipe down from the top edge first.")));
        addDividerRow(menu, iconRow(R.drawable.ic_pen,
                t("การใช้ปากกาและการเปิดแอพ", "Pen controls and launch modes"),
                t("เลือกใช้เฉพาะปากกาหรือกำหนดให้ปากกาอยู่ใกล้จอเมื่อแตะด้านข้างสองครั้ง เปิดใช้ Alt + Space หรือแตะแถบสถานะสองครั้งได้ด้วย ตั้งค่าให้แอพเปิดเป็นหน้าต่างลอย แบ่งหน้าจอ หรือเต็มจอ",
                        "Set pen-only input or require the pen to be near the screen for a side double-tap. You can also enable Alt + Space or double-tapping the status bar. Choose Floating, Split screen, or Full screen for app shortcuts.")));
        addTop(body, menu, 14);

        // Section 3: Built-in tools
        LinearLayout tools = card();
        tools.addView(sectionHeading(t("3. เครื่องมือในตัว (Built-in Tools)", "3. Built-in Tools")));
        addDividerRow(tools, iconRow(R.drawable.ic_float,
                t("Floating window (หน้าต่างลอย)", "Floating window"),
                t("ย่อแอพที่เปิดเต็มจออยู่ลงเป็นหน้าต่างลอยอย่างนุ่มนวล (จดจำขนาดที่คุณเคย resize แยกตามแอพ) และเมื่อแอพกำลังลอยอยู่แล้วแตะไอคอนเดิมบน Home, Dock หรือในเมนู หน้าต่างนั้นจะกระพริบแสงสีขาวพร้อม dim รอบนอกเพื่อบอกตำแหน่ง",
                        "Smoothly shrinks the active full-screen app into a floating window (remembering your resized scale per app). Tapping an already-floating app on Home, the dock, or the menu highlights it with a soft white heartbeat glow and spotlight dim.")));
        addDividerRow(tools, iconRow(R.drawable.ic_split,
                t("Split screen (แบ่งหน้าจอ)", "Split screen"),
                t("ย่อแอพปัจจุบันไปครึ่งจอแล้วเปิดหน้าเลือกแอพคู่กัน (มีทั้งจากเมนู แอพล่าสุด และช่องค้นหาทันที) รองรับทั้งแนวนอน แนวตั้ง และการหมุนจอ กด Close หรือ Back เพื่อขยายแอพหลักกลับเต็มจอ",
                        "Shrinks the active app to one half and opens a second-app picker with pinned shortcuts, recent apps, and instant search. It adjusts when you rotate the screen. Tap Close or press Back to expand back to full screen.")));
        addDividerRow(tools, iconRow(R.drawable.ic_pen,
                t("กดค้างเพื่อเลือกคำสั่งเฉพาะครั้งนี้", "Press and hold for more options"),
                t("แตะเครื่องมือเพื่อใช้งานตามปกติ กดค้างที่หนึ่งในสี่เครื่องมือด้านล่าง หรือแตะปุ่ม ⋯ ท้ายแถวถ้ามี แล้วเลือกคำสั่งที่ต้องการใช้เฉพาะครั้งนี้",
                        "Tap a tool to run it as usual. Press and hold one of the next four tools or tap ⋯ at the end of its row when available. Choose an option to use it once without changing your settings.")));
        addDividerRow(tools, iconRow(R.drawable.ic_circle_search,
                t("วงเพื่อค้นหา", "Circle to Search"),
                t("กดค้างเพื่อเลือกค้นหา แชร์ คัดลอก หรือบันทึก แล้ววงพื้นที่เพื่อใช้คำสั่งทันที ทั้งสี่ตัวเลือกยังอยู่แม้ซ่อนปุ่มที่แสดงหลังวง แตะรูปเฟืองข้างเครื่องมือใน PenDock เพื่อเลือก Google Lens หรือ Baidu 识图 หรือตั้งค่าปุ่มหลังวง หากซ่อนปุ่มเสริมทั้งหมด การแตะปกติแล้ววงจะเปิดการค้นหาทันที",
                        "Hold to choose Search, Share, Copy, or Save, then circle an area to run that action. All four choices remain available even if you hide buttons shown after circling. Use the gear in PenDock to choose Google Lens or Baidu 识图 and adjust those buttons. With all extras hidden, a regular tap followed by circling opens search directly.")));
        addDividerRow(tools, iconRow(R.drawable.ic_laser,
                t("ตัวชี้เลเซอร์", "Laser pointer"),
                t("แตะเพื่อเริ่มด้วยสีแดง หรือกดค้างเพื่อเลือกสีแดง เขียว หรือน้ำเงิน จ่อปากกาให้เห็นจุดเรืองแสงหรือลากให้เกิดเส้นที่ค่อย ๆ จาง แตะด้านข้างปากกาสองครั้ง กดย้อนกลับ หรือแตะปิดเพื่อออก",
                        "Tap to start in red or hold to choose red, green, or blue. Hover for a glowing dot or drag for a fading trail. Double-tap the pen, press Back, or tap Close to exit.")));
        addDividerRow(tools, iconRow(R.drawable.ic_extract_text,
                t("ดึงข้อความ", "Extract text"),
                t("แตะเพื่อลากกรอบ หรือกดค้างเพื่อเลือกกรอบหรือทั้งหน้าจอ เลือกข้อความจากผลลัพธ์เพื่อคัดลอกหรือแชร์ หากยังไม่มีชุดภาษา OCR ให้ดาวน์โหลดจากการตั้งค่าหรือแปลหน้าจอ",
                        "Tap to draw a box, or hold and choose Box or Full screen. Select the text you want to copy or share. Download an OCR language pack in Settings or Screen translate if needed.")));
        addDividerRow(tools, iconRow(R.drawable.ic_translate,
                t("แปลหน้าจอ (กดค้างเพื่อเลือกโหมดลากกรอบ ชี้แปล หรือทั้งหน้าจอ)", "Screen translate (hold for Box, Point, or Full screen)"),
                t("ดาวน์โหลดชุดภาษาที่ต้องการเพื่ออ่านข้อความบนเครื่องและแปลด้วย Google Translate รองรับทั้งลากกรอบแปล, ชี้แปลด้วยปากกา (คำ/บรรทัด) และแปลทั้งหน้าจอพร้อมกดค้างรูปตาดูต้นฉบับ",
                        "Download language packs as needed to read text on your device and translate it with Google Translate. Supports Box drag, stylus Hover/Point (word or line), and Full-screen in-place overlay with hold-to-peek.")));
        addDividerRow(tools, iconRow(R.drawable.ic_capture,
                t("Screenshot & Lock screen", "Screenshot & Lock screen"),
                t("สั่งแคปหน้าจอหรือล็อกหน้าจอได้ทันทีจากในเมนูโดยไม่ต้องเอื้อมกดปุ่มข้างเครื่อง",
                        "Trigger the system screenshot or lock screen directly from the menu without reaching for hardware buttons.")));
        addTop(body, tools, 14);

        // Section 4: Excluded apps, widget & MatePad tips
        LinearLayout tips = card();
        tips.addView(sectionHeading(t("4. แอพยกเว้น วิดเจ็ต และทิปสำหรับ MatePad", "4. Exclusions, Widget & MatePad Tips")));
        addDividerRow(tips, iconRow(R.drawable.ic_excluded,
                t("Excluded apps (แอพยกเว้น)", "Excluded apps"),
                t("เพิ่มแอพวาดรูปหรือจดโน้ตที่ไม่อยากให้เมนูเปิดทับตอนดับเบิลแทปปากกา (ระบบยกเว้น GoPaint, Notes และ Notepad ไว้ให้เป็นค่าเริ่มต้น)",
                        "Add drawing or note-taking apps where you want double-tap to stay native (GoPaint, Notes, and Notepad are excluded by default).")));
        addDividerRow(tips, iconRow(R.drawable.ic_pen,
                t("วิดเจ็ตแบตเตอรี่ปากกา (Pen Battery)", "Pen Battery Widget"),
                t("เพิ่มวิดเจ็ต Pen Battery (Resizable) บนหน้า Home กดค้างแล้วลากขอบเพื่อปรับขนาดเป็น 1×1, สี่เหลี่ยมใหญ่, แนวนอน หรือแนวตั้ง",
                        "Add Pen Battery (Resizable) from the Home widget picker. Press and hold to resize between 1×1, large square, wide, and tall layouts.")));
        addDividerRow(tips, iconRow(R.drawable.ic_info,
                t("กัน HarmonyOS ปิดแอพเบื้องหลัง", "Keep running on HarmonyOS"),
                t("ไปที่ แบตเตอรี่ → Launch manager ปิด Manage automatically ของ PenDock แล้วเปิด Run in background จากนั้นในหน้าแอพล่าสุดให้ปัดการ์ด PenDock ลงเพื่อล็อกไว้",
                        "In Battery → Launch manager, turn off Manage automatically for PenDock and enable Run in background. You can also swipe down on PenDock in Recent tasks to lock it.")));
        addTop(body, tips, 14);
    }

    private TextView sectionHeading(String title) {
        TextView view = Ui.text(this, title, 16, colors.text, true);
        view.setPadding(0, 0, 0, dp(6));
        view.setAccessibilityHeading(true);
        return view;
    }

    private LinearLayout stepRow(String number, String title, String detail) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.TOP);
        row.setPadding(0, dp(10), 0, dp(10));

        TextView badge = Ui.text(this, number, 13, colors.accent, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.shape(this, colors.accentWash, 14));
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(28), dp(28));
        badgeParams.topMargin = dp(2);
        row.addView(badge, badgeParams);

        LinearLayout textCol = Ui.column(this);
        textCol.addView(Ui.text(this, title, 15, colors.text, true));
        addTop(textCol, Ui.text(this, detail, 13, colors.muted, false), 3);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1);
        textParams.setMarginStart(dp(12));
        row.addView(textCol, textParams);
        return row;
    }

    private LinearLayout iconRow(int iconRes, String title, String detail) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.TOP);
        row.setPadding(0, dp(10), 0, dp(10));

        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.shape(this, colors.accentWash, 10));
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(colors.accent));
        badge.addView(icon, new FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER));
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(34), dp(34));
        badgeParams.topMargin = dp(2);
        row.addView(badge, badgeParams);

        LinearLayout textCol = Ui.column(this);
        textCol.addView(Ui.text(this, title, 15, colors.text, true));
        addTop(textCol, Ui.text(this, detail, 13, colors.muted, false), 3);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1);
        textParams.setMarginStart(dp(12));
        row.addView(textCol, textParams);
        return row;
    }

    private LinearLayout card() {
        LinearLayout card = Ui.column(this);
        int pad = dp(18);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(Ui.border(this, colors.surface, 18, colors.border));
        return card;
    }

    private void addDividerRow(LinearLayout container, View row) {
        if (container.getChildCount() > 1) {
            View divider = new View(this);
            divider.setBackgroundColor(colors.border);
            container.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        container.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addTop(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(topDp);
        parent.addView(child, params);
    }

    private String t(String th, String en) {
        return thai ? th : en;
    }

    private int dp(float value) {
        return Ui.dp(this, value);
    }
}
