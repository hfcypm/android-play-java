package com.playhm.android.feature.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.domain.repository.SettingsRepository;
import com.playhm.android.core.domain.usecase.CredentialValidationError;
import com.playhm.android.core.model.UserSettings;
import com.playhm.android.core.ui.ext.UiExtensions;
import com.playhm.android.feature.auth.databinding.ActivityAuthBinding;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class AuthActivity extends AppCompatActivity {
    public static final String EXTRA_REGISTER = "extra_register";

    @NonNull public static Intent createIntent(@NonNull Context context, boolean register) {
        return new Intent(context, AuthActivity.class).putExtra(EXTRA_REGISTER, register);
    }

    @Inject SettingsRepository settingsRepository;
    private ActivityAuthBinding binding;
    private AuthViewModel viewModel;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        UserSettings settings = settingsRepository.getUserSettings().getValue();
        getTheme().applyStyle(PlayHmThemeManager.skinOverlayResId(settings.skin), true);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.skinDecorAuth.setSkin(settings.skin);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        ViewCompat.setOnApplyWindowInsetsListener(binding.layoutAuthRoot, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), bars.top, v.getPaddingRight(), bars.bottom);
            return insets;
        });
        binding.btnAuthBack.setOnClickListener(v -> finish());
        binding.btnAuthSwitchMode.setOnClickListener(v -> viewModel.toggleMode());
        binding.btnAuthSubmit.setOnClickListener(v -> viewModel.submit(
            binding.etUsername.getText() != null ? binding.etUsername.getText().toString() : "",
            binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "",
            binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString() : ""
        ));
        binding.footerAuth.tvFooterOfficialLink.setOnClickListener(v -> UiExtensions.openExternalBrowser(this, "https://www.wanandroid.com"));

        UiExtensions.observe(this, viewModel.uiState, state -> {
            boolean reg = state.mode == AuthMode.REGISTER;
            String title = getString(reg ? com.playhm.android.core.designsystem.R.string.auth_register : com.playhm.android.core.designsystem.R.string.auth_login);
            binding.tvAuthHeaderTitle.setText(title);
            binding.tvAuthSubtitle.setText(title);
            binding.etConfirmPassword.setVisibility(reg ? View.VISIBLE : View.GONE);
            binding.btnAuthSubmit.setEnabled(!state.isSubmitting);
            binding.btnAuthSubmit.setAlpha(state.isSubmitting ? 0.65f : 1f);
            binding.btnAuthSubmit.setText(state.isSubmitting
                ? getString(reg ? com.playhm.android.core.designsystem.R.string.auth_registering : com.playhm.android.core.designsystem.R.string.auth_signing_in)
                : title);
            binding.btnAuthSwitchMode.setText(getString(reg
                ? com.playhm.android.core.designsystem.R.string.auth_switch_to_login
                : com.playhm.android.core.designsystem.R.string.auth_switch_to_register));
            String err = null;
            if (state.validationError == CredentialValidationError.USERNAME_TOO_SHORT) err = getString(com.playhm.android.core.designsystem.R.string.error_username_short);
            else if (state.validationError == CredentialValidationError.PASSWORD_TOO_SHORT) err = getString(com.playhm.android.core.designsystem.R.string.error_password_short);
            else if (state.validationError == CredentialValidationError.PASSWORD_MISMATCH) err = getString(com.playhm.android.core.designsystem.R.string.error_password_mismatch);
            else if (state.networkError != null) err = UiExtensions.toFriendlyMessage(state.networkError, this);
            binding.tvAuthError.setVisibility(err != null && !err.isBlank() ? View.VISIBLE : View.GONE);
            binding.tvAuthError.setText(err);
        });

        UiExtensions.observeEvents(this, viewModel.events, ev -> {
            if (ev instanceof AuthUiEvent.Authenticated a) {
                Toast.makeText(this, getString(a.mode == AuthMode.REGISTER
                    ? com.playhm.android.core.designsystem.R.string.register_success
                    : com.playhm.android.core.designsystem.R.string.login_success), Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK); finish();
            } else if (ev instanceof AuthUiEvent.AlreadyLoggedIn) {
                Toast.makeText(this, getString(com.playhm.android.core.designsystem.R.string.login_already_logged), Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
}
