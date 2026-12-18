package com.playhm.android.feature.auth;

import androidx.annotation.NonNull;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.AuthRepository;
import com.playhm.android.core.domain.repository.AuthSessionState;
import com.playhm.android.core.domain.usecase.*;
import com.playhm.android.core.model.User;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class AuthViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final LoginUseCase loginUseCase;
    private final RegisterUseCase registerUseCase;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<AuthUiState> _uiState;
    public final StateHolder<AuthUiState> uiState;
    private final MutableEventHolder<AuthUiEvent> _events = new MutableEventHolder<>();
    public final EventHolder<AuthUiEvent> events = _events;

    @Inject
    public AuthViewModel(SavedStateHandle savedStateHandle, AuthRepository authRepository,
                         LoginUseCase loginUseCase, RegisterUseCase registerUseCase, PlayHmExecutors executors) {
        this.authRepository = authRepository;
        this.loginUseCase = loginUseCase; this.registerUseCase = registerUseCase; this.executors = executors;
        Boolean reg = savedStateHandle.get(AuthActivity.EXTRA_REGISTER);
        _uiState = new MutableStateHolder<>(new AuthUiState(Boolean.TRUE.equals(reg) ? AuthMode.REGISTER : AuthMode.LOGIN, false, null, null));
        uiState = _uiState;
        if (authRepository.getSessionState().getValue() instanceof AuthSessionState.Authenticated) {
            _events.emit(AuthUiEvent.AlreadyLoggedIn.INSTANCE);
        }
    }

    public void toggleMode() {
        _uiState.update(s -> s.withMode(s.mode == AuthMode.LOGIN ? AuthMode.REGISTER : AuthMode.LOGIN));
    }

    public void submit(@NonNull String username, @NonNull String password, @NonNull String confirmPassword) {
        AuthUiState cur = _uiState.getValue();
        if (cur.isSubmitting) return;
        AuthMode mode = cur.mode;
        CredentialValidationError v = mode == AuthMode.LOGIN
            ? loginUseCase.validate(username, password)
            : registerUseCase.validate(username, password, confirmPassword);
        if (v != null) { _uiState.update(s -> s.withSubmitting(false, v, null)); return; }
        _uiState.update(s -> s.withSubmitting(true, null, null));
        var sessions = authRepository.sessionFence();
        long generation = sessions.current();
        scope.submit(executors.io, () -> {
            AppResult<User> res;
            try {
                res = sessions.inRequest(generation, () -> mode == AuthMode.LOGIN ? loginUseCase.invoke(username, password)
                    : registerUseCase.invoke(username, password, confirmPassword));
            } catch (java.util.concurrent.CancellationException cancelled) {
                if (!scope.isCancelled()) _uiState.update(s -> s.withSubmitting(false, null, null));
                return;
            }
            if (res instanceof AppResult.Success<?>) {
                _uiState.update(s -> s.withSubmitting(false, null, null));
                _events.emit(new AuthUiEvent.Authenticated(mode));
            } else if (res instanceof AppResult.Error<User> err) {
                _uiState.update(s -> s.withSubmitting(false, null, err.error));
            }
        });
    }

    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}
