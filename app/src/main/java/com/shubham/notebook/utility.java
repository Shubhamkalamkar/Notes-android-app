package com.shubham.notebook;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthProvider;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class utility {

    static void showToast(Context context, String message) {
        if (context == null || message == null || message.isEmpty()) {
            return;
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    static boolean isUserAuthorized(@Nullable FirebaseUser user) {
        if (user == null) {
            return false;
        }
        if (user.isEmailVerified()) {
            return true;
        }
        for (UserInfo info : user.getProviderData()) {
            String providerId = info.getProviderId();
            if (!FirebaseAuthProvider.PROVIDER_ID.equals(providerId)
                    && !EmailAuthProvider.PROVIDER_ID.equals(providerId)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    static CollectionReference getCollectionReferenceForNotes() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            return null;
        }
        return FirebaseFirestore.getInstance()
                .collection("notes")
                .document(currentUser.getUid())
                .collection("my_notes");
    }

    static String timestampToString(@Nullable Timestamp timestamp) {
        if (timestamp == null) {
            return "";
        }
        return formatDate(timestamp.toDate());
    }

    static String formatDate(@Nullable Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date);
    }

    static boolean isValidPassword(@Nullable String password) {
        return password != null && password.length() >= 6;
    }

    static boolean isValidNoteTitle(@Nullable String title) {
        return title != null && !title.trim().isEmpty();
    }

    static boolean matchesNoteQuery(@Nullable String title, @Nullable String content, @Nullable String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        String needle = query.trim().toLowerCase(Locale.getDefault());
        String safeTitle = title != null ? title.toLowerCase(Locale.getDefault()) : "";
        String safeContent = content != null ? content.toLowerCase(Locale.getDefault()) : "";
        return safeTitle.contains(needle) || safeContent.contains(needle);
    }

    static GoogleSignInClient getGoogleSignInClient(@NonNull Context context) {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(context.getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        return GoogleSignIn.getClient(context, gso);
    }

    static void applySystemBarInsets(@NonNull Activity activity, @NonNull View rootView, boolean forceDarkStatusIcons) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), rootView);
        if (controller != null) {
            boolean isNight = (activity.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            controller.setAppearanceLightStatusBars(forceDarkStatusIcons && !isNight);
        }

        final int initialLeft = rootView.getPaddingLeft();
        final int initialTop = rootView.getPaddingTop();
        final int initialRight = rootView.getPaddingRight();
        final int initialBottom = rootView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime()
            );
            v.setPadding(
                    initialLeft + insets.left,
                    initialTop + insets.top,
                    initialRight + insets.right,
                    initialBottom + insets.bottom
            );
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(rootView);
    }

    static void applyHeaderAndBodyInsets(@NonNull Activity activity,
                                           @NonNull View rootView,
                                           @NonNull View headerView,
                                           @NonNull View bodyView) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), rootView);
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
        }

        final int hLeft = headerView.getPaddingLeft();
        final int hTop = headerView.getPaddingTop();
        final int hRight = headerView.getPaddingRight();
        final int hBottom = headerView.getPaddingBottom();

        final int bLeft = bodyView.getPaddingLeft();
        final int bTop = bodyView.getPaddingTop();
        final int bRight = bodyView.getPaddingRight();
        final int bBottom = bodyView.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime()
            );
            headerView.setPadding(
                    hLeft + insets.left,
                    hTop + insets.top,
                    hRight + insets.right,
                    hBottom
            );
            bodyView.setPadding(
                    bLeft + insets.left,
                    bTop,
                    bRight + insets.right,
                    bBottom + insets.bottom
            );
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(rootView);
    }

    static boolean isNetworkAvailable(@NonNull Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network activeNetwork = cm.getActiveNetwork();
        if (activeNetwork == null) {
            return false;
        }
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(activeNetwork);
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    @NonNull
    static String getErrorMessage(@Nullable Exception exception, @NonNull String fallback) {
        if (exception != null && exception.getLocalizedMessage() != null
                && !exception.getLocalizedMessage().trim().isEmpty()) {
            return exception.getLocalizedMessage();
        }
        return fallback;
    }
}
