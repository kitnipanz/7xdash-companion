package com.kooo.evcam.light;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * The Stargate page of MainActivity (side rail, Settings). Shows the design library; opening a
 * design pushes the editor on this page's own back stack, so Back (the ← or the car's back) returns
 * to the library, the same way Settings goes back from its inner screens.
 */
public class StargatePageFragment extends Fragment {

    private static final int CONTAINER_ID = View.generateViewId();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        FrameLayout box = new FrameLayout(requireContext());
        box.setId(CONTAINER_ID);
        return box;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState == null) {
            getChildFragmentManager().beginTransaction()
                    .replace(CONTAINER_ID, new StargateLibraryFragment())
                    .commit();
        }
    }

    /** Opens the editor over the library. */
    void openEditor(Bundle args) {
        StargateEditorFragment editor = new StargateEditorFragment();
        editor.setArguments(args);
        if (com.kooo.evcam.ui.MotionPolicy.decorative(requireContext())) {
            editor.setEnterTransition(new com.google.android.material.transition.MaterialSharedAxis(
                    com.google.android.material.transition.MaterialSharedAxis.Z, true));
            editor.setReturnTransition(new com.google.android.material.transition.MaterialSharedAxis(
                    com.google.android.material.transition.MaterialSharedAxis.Z, false));
        }
        getChildFragmentManager().beginTransaction()
                .replace(CONTAINER_ID, editor)
                .addToBackStack("editor")
                .commit();
    }

    /** Back from the editor to the library. */
    void closeEditor() {
        getChildFragmentManager().popBackStack();
    }
}
