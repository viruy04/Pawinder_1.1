package com.example.pawinder_11.ui.favorites;

final class AvatarSelection {
    private AvatarSelection() {}

    static Integer effectiveId(int localAvatarId, Integer profileAvatarId) {
        return localAvatarId != -1 ? Integer.valueOf(localAvatarId) : profileAvatarId;
    }

    static String diagnostic(
            int localAvatarId, Integer profileAvatarId, Integer effectiveId, boolean defaultImage) {
        return "stage=bind_profile localPresent="
                + (localAvatarId != -1)
                + " profilePresent="
                + (profileAvatarId != null)
                + " effectivePresent="
                + (effectiveId != null)
                + " defaultImage="
                + defaultImage;
    }
}
