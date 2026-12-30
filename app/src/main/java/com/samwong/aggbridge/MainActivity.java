package com.samwong.aggbridge;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int CREATE_FILE = 42;
    private EditText luaEditor;
    private EditText requestEditor;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
    }

    private void buildUi() {
        int pad = dp(16);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);

        TextView title = new TextView(this);
        title.setText("AGG AI Bridge");
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(title);

        TextView intro = new TextView(this);
        intro.setText("Lua 腳本助手 · 第一版本機測試版\n只分析及編輯文字，不會執行腳本或修改遊戲記憶體。");
        intro.setTextSize(14);
        intro.setPadding(0, dp(8), 0, dp(16));
        body.addView(intro);

        TextView requestLabel = label("用自然語言描述你想修改的內容");
        body.addView(requestLabel);
        requestEditor = new EditText(this);
        requestEditor.setMinLines(2);
        requestEditor.setHint("例如：幫我為這段 Lua 加上說明註解");
        body.addView(requestEditor, matchWrap());

        TextView codeLabel = label("Lua 腳本");
        codeLabel.setPadding(0, dp(16), 0, dp(6));
        body.addView(codeLabel);
        luaEditor = new EditText(this);
        luaEditor.setGravity(Gravity.TOP | Gravity.START);
        luaEditor.setTextSize(13);
        luaEditor.setTypeface(android.graphics.Typeface.MONOSPACE);
        luaEditor.setMinLines(12);
        luaEditor.setText("-- 在這裡貼上或編輯 Lua 腳本\nprint('Hello AGG AI Bridge')\n");
        body.addView(luaEditor, matchWrap());

        Button analyze = new Button(this);
        analyze.setText("分析 Lua");
        analyze.setOnClickListener(v -> analyzeLua());
        body.addView(analyze, matchWrap());

        Button apply = new Button(this);
        apply.setText("按要求修改（預覽）");
        apply.setOnClickListener(v -> applyRequest());
        body.addView(apply, matchWrap());

        Button save = new Button(this);
        save.setText("匯出 Lua 檔案");
        save.setOnClickListener(v -> exportLua());
        body.addView(save, matchWrap());

        Button screen = new Button(this);
        screen.setText("螢幕理解功能（尚未啟用）");
        screen.setOnClickListener(v -> Toast.makeText(this,
                "螢幕擷取/OCR 尚未加入，這個版本不會在背景讀取畫面。", Toast.LENGTH_LONG).show());
        body.addView(screen, matchWrap());

        status = label("狀態：就緒。這版使用本機規則分析，尚未連接雲端 AI。");
        status.setPadding(0, dp(14), 0, dp(20));
        body.addView(status);

        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
    }

    private TextView label(String value) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(14);
        return t;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void analyzeLua() {
        String code = luaEditor.getText().toString();
        StringBuilder report = new StringBuilder("分析結果：\n");
        char quote = 0;
        boolean escaped = false;
        int line = 1;
        int[] stack = new int[code.length()];
        char[] opens = new char[code.length()];
        int top = 0;
        boolean mismatch = false;

        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '\n') line++;
            if (quote != 0) {
                if (escaped) escaped = false;
                else if (c == '\\') escaped = true;
                else if (c == quote) quote = 0;
                continue;
            }
            if (c == '\'' || c == '"') { quote = c; continue; }
            if (c == '-' && i + 1 < code.length() && code.charAt(i + 1) == '-') {
                while (i < code.length() && code.charAt(i) != '\n') i++;
                line++;
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                stack[top] = line; opens[top++] = c;
            } else if (c == ')' || c == ']' || c == '}') {
                char expected = c == ')' ? '(' : c == ']' ? '[' : '{';
                if (top == 0 || opens[top - 1] != expected) mismatch = true;
                else top--;
            }
        }

        if (quote != 0) report.append("- 可能有未關閉的字串引號。\n");
        if (mismatch) report.append("- 括號配對不正確。\n");
        if (top > 0) report.append("- 有 ").append(top).append(" 個括號未關閉。\n");
        if (quote == 0 && !mismatch && top == 0) report.append("- 引號及括號基本配對正常。\n");
        report.append("- 這是快速檢查，並非完整 Lua 編譯器。\n");
        report.append("- 不會執行 searchNumber、editAll 或其他 GG 操作。");
        status.setText(report.toString());
    }

    private void applyRequest() {
        String request = requestEditor.getText().toString().trim();
        String code = luaEditor.getText().toString();
        if (request.isEmpty()) {
            status.setText("請先輸入修改要求。");
            return;
        }
        String lower = request.toLowerCase();
        if (request.contains("註解") || lower.contains("comment")) {
            StringBuilder out = new StringBuilder("-- 修改說明：").append(request).append('\n');
            out.append(code);
            luaEditor.setText(out.toString());
            status.setText("已按要求在腳本開頭加入說明註解。請檢查內容後再匯出。");
        } else if (request.contains("清空")) {
            luaEditor.setText("");
            status.setText("編輯區已清空。");
        } else {
            status.setText("本機版暫時未識別這種修改要求。現時只支援加入說明註解及清空編輯區；尚未接上真正 AI 模型。");
        }
    }

    private void exportLua() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, "agg_script.lua");
        startActivityForResult(intent, CREATE_FILE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CREATE_FILE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("無法開啟檔案");
                out.write(luaEditor.getText().toString().getBytes(StandardCharsets.UTF_8));
                status.setText("Lua 檔案已匯出。");
            } catch (Exception e) {
                status.setText("匯出失敗：" + e.getMessage());
            }
        }
    }
}
