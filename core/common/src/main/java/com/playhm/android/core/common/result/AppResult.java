package com.playhm.android.core.common.result;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.error.WanError;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.function.Function;

public abstract class AppResult<T> {
    private AppResult() {
    }

    @FunctionalInterface
    public interface ThrowingSupplier<T> {
        T get() throws Throwable;
    }

    public static final class Success<T> extends AppResult<T> {
        public final T data;

        public Success(T data) {
            this.data = data;
        }

        @Override public boolean isSuccess() { return true; }
        @Override public T getData() { return data; }
        @Nullable @Override public WanError getError() { return null; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Success<?> that)) return false;
            return Objects.equals(data, that.data);
        }

        @Override public int hashCode() { return Objects.hash(data); }
        @NonNull @Override public String toString() { return "Success(" + data + ")"; }
    }

    public static final class Error<T> extends AppResult<T> {
        @NonNull public final WanError error;

        public Error(@NonNull WanError error) {
            this.error = Objects.requireNonNull(error);
        }

        @Override public boolean isSuccess() { return false; }
        @Nullable @Override public T getData() { return null; }
        @NonNull @Override public WanError getError() { return error; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Error<?> that)) return false;
            return Objects.equals(error, that.error);
        }

        @Override public int hashCode() { return Objects.hash(error); }
        @NonNull @Override public String toString() { return "Error(" + error + ")"; }
    }

    public static <T> Success<T> success(T data) { return new Success<>(data); }
    public static <T> Error<T> error(@NonNull WanError error) { return new Error<>(error); }

    public abstract boolean isSuccess();
    public boolean isError() { return !isSuccess(); }
    public abstract T getData();
    @Nullable public abstract WanError getError();

    @Nullable
    public T getOrNull() { return isSuccess() ? getData() : null; }

    public T getOrThrow() throws WanError {
        if (isSuccess()) return getData();
        WanError err = getError();
        throw err != null ? err : WanError.network("Unknown error");
    }

    @NonNull
    public <R> AppResult<R> map(@NonNull Function<T, R> transform) {
        if (this instanceof Success<T> s) {
            return new Success<>(transform.apply(s.data));
        }
        return new Error<>(Objects.requireNonNull(getError()));
    }

    @NonNull
    public AppResult<T> onSuccess(@NonNull Consumer<T> action) {
        if (this instanceof Success<T> s) action.accept(s.data);
        return this;
    }

    @NonNull
    public AppResult<T> onError(@NonNull Consumer<WanError> action) {
        if (this instanceof Error<T> e) action.accept(e.error);
        return this;
    }

    @NonNull
    public static <T> AppResult<T> runWanCatching(@NonNull ThrowingSupplier<T> block) {
        try {
            return new Success<>(block.get());
        } catch (CancellationException ce) {
            throw ce;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            CancellationException ce = new CancellationException("Task interrupted");
            ce.initCause(ie);
            throw ce;
        } catch (Throwable t) {
            if (t instanceof VirtualMachineError vme) throw vme;
            return new Error<>(WanError.fromThrowable(t));
        }
    }
}
