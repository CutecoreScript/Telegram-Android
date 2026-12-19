package org.telegram.ui;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.telegram.messenger.*;
import org.telegram.messenger.cutecore.CutecoreApi;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.tgnet.TLRPC;

public class CutecoreLoginActivity extends BaseFragment {

    private EditText phoneField, codeField;
    private TextView status;
    private Button button;

    @Override
    public View createView(Context context) {
        actionBar.setTitle("CutecoreGram");
        actionBar.setAddToContainer(false);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = AndroidUtilities.dp(24);
        root.setPadding(p, AndroidUtilities.dp(80), p, p);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        TextView title = new TextView(context);
        title.setText("Вход в CutecoreGram");
        title.setTextSize(24);
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(title);

        phoneField = new EditText(context);
        phoneField.setHint("+7 999 XXX-XX-XX");
        phoneField.setInputType(InputType.TYPE_CLASS_PHONE);
        root.addView(phoneField, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 24, 0, 0));

        codeField = new EditText(context);
        codeField.setHint("Код из бота");
        codeField.setInputType(InputType.TYPE_CLASS_TEXT);
        root.addView(codeField, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 0));

        button = new Button(context);
        button.setText("Войти");
        button.setOnClickListener(v -> doLogin());
        root.addView(button, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 16, 0, 0));

        status = new TextView(context);
        status.setTextColor(0xffdd3333);
        root.addView(status, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 0));

        fragmentView = root;
        return fragmentView;
    }

    private void doLogin() {
        final String phone = CutecoreApi.normalizePhone(phoneField.getText().toString());
        final String code = codeField.getText().toString().trim();
        if (phone == null) { status.setText("Неверный формат. Нужен номер +7 999 XXX-XX-XX"); return; }
        if (code.isEmpty()) { status.setText("Введите код"); return; }
        button.setEnabled(false);
        status.setText("");

        Utilities.globalQueue.postRunnable(() -> {
            String error = null;
            try {
                Context ctx = ApplicationLoader.applicationContext;
                CutecoreApi.load(ctx);
                CutecoreApi.signIn(ctx);
                String existing = CutecoreApi.get("claims/" + phone);
                if (existing == null || existing.equals("null")) {
                    CutecoreApi.claimPhone(phone, code);
                } else if (!existing.contains(CutecoreApi.getUid())) {
                    throw new Exception("Номер уже используется на другом устройстве");
                }
            } catch (Exception e) {
                error = "Неверный код или номер недоступен";
                FileLog.e(e);
            }
            final String err = error;
            AndroidUtilities.runOnUIThread(() -> {
                button.setEnabled(true);
                if (err != null) { status.setText(err); return; }
                onLoginSuccess(phone);
            });
        });
    }

    private void onLoginSuccess(String phone) {
        // Локальный «пользователь», чтобы приложение считало клиент активированным
        TLRPC.TL_user user = new TLRPC.TL_user();
        user.id = Long.parseLong(phone);
        user.phone = phone;
        user.first_name = "";
        user.last_name = "";
        UserConfig cfg = UserConfig.getInstance(currentAccount);
        cfg.setCurrentUser(user);
        cfg.saveConfig(true);
        // Шаг 1.4 (следующее сообщение): здесь откроем экран профиля
        presentFragment(new DialogsActivity(null), true);
    }
}
