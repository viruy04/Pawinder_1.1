package com.example.pawinder_11;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.pawinder_11.logic.feed.AlternativeFeedLogic;
import com.example.pawinder_11.logic.feed.DefaultFeedLogic;
import com.example.pawinder_11.logic.feed.FeedLogic;
import com.example.pawinder_11.logic.feed.FeedLogicContract;
import org.junit.Test;

public class PhotoUrlBoundaryTest {
    private static final String BASE = "https://pawinder-server.onrender.com/";
    private static final String RELATIVE = "/images/rex.jpg";
    private static final String EXPECTED = "https://pawinder-server.onrender.com/images/rex.jpg";

    @Test
    public void relativePhoto_hasExactlyOneSeparatingSlash() {
        for (FeedLogicContract logic :
                new FeedLogicContract[] {new DefaultFeedLogic(), new AlternativeFeedLogic()}) {
            assertEquals(EXPECTED, logic.resolvePhotoUrl(RELATIVE, BASE));
            assertEquals(
                    EXPECTED,
                    logic.resolvePhotoUrl(RELATIVE, BASE.substring(0, BASE.length() - 1)));
            assertEquals(
                    "https://cdn.test/x.jpg",
                    logic.resolvePhotoUrl(" https://cdn.test/x.jpg ", BASE));
            assertNull(logic.resolvePhotoUrl(" ", BASE));
        }
        assertEquals(EXPECTED, FeedLogic.resolvePhotoUrl(RELATIVE, BASE));
    }
}
