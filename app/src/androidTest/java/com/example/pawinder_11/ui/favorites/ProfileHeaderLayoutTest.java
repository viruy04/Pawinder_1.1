package com.example.pawinder_11.ui.favorites;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pawinder_11.R;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ProfileHeaderLayoutTest {
    private static final String LONG_NAME = "АлександраАлександраАлександраАлександраМария";
    private static final String SURNAME = "Константинопольская";

    @Test
    public void longNameAndSurnameDoNotMoveAvatarOrClip() {
        InstrumentationRegistry.getInstrumentation()
                .runOnMainSync(() -> {
                    checkHeader(360, 640, Configuration.ORIENTATION_PORTRAIT, 1f);
                    checkHeader(360, 640, Configuration.ORIENTATION_PORTRAIT, 1.5f);
                    checkHeader(640, 360, Configuration.ORIENTATION_LANDSCAPE, 1.5f);
                });
    }

    private static void checkHeader(int width, int height, int orientation, float fontScale) {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Configuration config = new Configuration(app.getResources().getConfiguration());
        config.orientation = orientation;
        config.screenWidthDp = width;
        config.screenHeightDp = height;
        config.fontScale = fontScale;
        Context context =
                new ContextThemeWrapper(
                        app.createConfigurationContext(config), R.style.Theme_Pawinder_11);
        View screen = LayoutInflater.from(context).inflate(R.layout.fragment_favorites, null);
        TextView name = screen.findViewById(R.id.tvName);
        TextView surname = screen.findViewById(R.id.tvSurname);
        View avatar = screen.findViewById(R.id.ivAvatar);
        View avatarContainer = screen.findViewById(R.id.avatarContainer);
        name.setText("Анна");
        surname.setText(SURNAME);
        surname.setVisibility(View.VISIBLE);
        layout(screen, width, height);
        int initialTop = avatarContainer.getTop();

        assertEquals(45, LONG_NAME.length());
        name.setText(LONG_NAME);
        layout(screen, width, height);

        assertEquals(
                "Avatar position must not depend on name height",
                initialTop,
                avatarContainer.getTop());
        assertEquals(dp(screen, 96), avatar.getWidth());
        assertEquals(dp(screen, 96), avatar.getHeight());
        assertTrue("The whole avatar must still be clickable", avatar.isClickable());
        assertTrue("Surname belongs below the full name", surname.getTop() >= name.getBottom());
        assertTextFits(name);
        assertTextFits(surname);
    }

    private static void assertTextFits(TextView text) {
        android.text.Layout layout = text.getLayout();
        assertNotNull(layout);
        int lastLine = layout.getLineCount() - 1;
        assertTrue(text.getWidth() > 0);
        assertEquals(text.getText().length(), layout.getLineEnd(lastLine));
        assertTrue(layout.getHeight() <= text.getHeight());
        for (int line = 0; line <= lastLine; line++) {
            assertEquals(0, layout.getEllipsisCount(line));
            assertTrue(layout.getLineWidth(line) <= layout.getWidth() + 1);
        }
    }

    private static void layout(View screen, int width, int height) {
        int w = dp(screen, width);
        int h = dp(screen, height);
        screen.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, w, h);
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
