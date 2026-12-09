package com.limelight.grid;

import android.content.Context;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.limelight.PcView;
import com.limelight.R;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.PairingManager;
import com.limelight.preferences.PreferenceConfiguration;

import java.io.File;
import java.util.Collections;
import java.util.Comparator;

public class PcGridAdapter extends GenericGridAdapter<PcView.ComputerObject> {

    public PcGridAdapter(Context context, PreferenceConfiguration prefs) {
        super(context, getLayoutIdForPreferences(prefs));
    }

    private static int getLayoutIdForPreferences(PreferenceConfiguration prefs) {
        return R.layout.pc_grid_item;
    }

    public void updateLayoutWithPreferences(Context context, PreferenceConfiguration prefs) {
        // This will trigger the view to reload with the new layout
        setLayoutId(getLayoutIdForPreferences(prefs));
    }

    public void addComputer(PcView.ComputerObject computer) {
        itemList.add(computer);
        sortList();
    }

    private void sortList() {
        Collections.sort(itemList, new Comparator<PcView.ComputerObject>() {
            @Override
            public int compare(PcView.ComputerObject lhs, PcView.ComputerObject rhs) {
                return lhs.details.name.toLowerCase().compareTo(rhs.details.name.toLowerCase());
            }
        });
    }

    public boolean removeComputer(PcView.ComputerObject computer) {
        return itemList.remove(computer);
    }

    /** 加载封面：gif 解码为可循环播放的动画 drawable，其余按位图采样加载。 */
    private Drawable loadIconDrawable(File iconFile) {
        if (iconFile == null) {
            return null;
        }
        if (iconFile.getName().toLowerCase().endsWith(".gif")
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                ImageDecoder.Source source = ImageDecoder.createSource(iconFile);
                return ImageDecoder.decodeDrawable(source);
            }
            catch (Exception e) {
                return null;
            }
        }
        android.graphics.Bitmap bitmap = com.limelight.utils.ComputerIconHelper
                .loadIconBitmap(iconFile, 250);
        return bitmap != null ? new android.graphics.drawable.BitmapDrawable(
                context.getResources(), bitmap) : null;
    }

    @Override
    public void populateView(View parentView, ImageView imgView, ProgressBar prgView, TextView txtView, ImageView overlayView, PcView.ComputerObject obj) {
        Drawable icon = loadIconDrawable(com.limelight.utils.ComputerIconHelper
                .getIconFile(context, obj.details.name));
        if (icon != null) {
            imgView.setImageDrawable(icon);
            imgView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            // GIF 封面循环播放
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    icon instanceof AnimatedImageDrawable) {
                ((AnimatedImageDrawable) icon).setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
                ((AnimatedImageDrawable) icon).start();
            }
        }
        else {
            imgView.setImageResource(R.drawable.ic_computer);
            imgView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }
        if (obj.details.state == ComputerDetails.State.ONLINE) {
            imgView.setAlpha(1.0f);
        }
        else {
            imgView.setAlpha(0.4f);
        }

        if (obj.details.state == ComputerDetails.State.UNKNOWN) {
            prgView.setVisibility(View.VISIBLE);
        }
        else {
            prgView.setVisibility(View.INVISIBLE);
        }

        String note = android.preference.PreferenceManager
                .getDefaultSharedPreferences(context)
                .getString("computer_note_" + obj.details.uuid, "");
        txtView.setText(note.isEmpty() ? obj.details.name : obj.details.name + "\n" + note);
        if (obj.details.state == ComputerDetails.State.ONLINE) {
            txtView.setAlpha(1.0f);
        }
        else {
            txtView.setAlpha(0.4f);
        }

        if (obj.details.state == ComputerDetails.State.OFFLINE) {
            overlayView.setImageResource(R.drawable.ic_pc_offline);
            overlayView.setAlpha(0.4f);
            overlayView.setVisibility(View.VISIBLE);
        }
        // We must check if the status is exactly online and unpaired
        // to avoid colliding with the loading spinner when status is unknown
        else if (obj.details.state == ComputerDetails.State.ONLINE &&
                obj.details.pairState == PairingManager.PairState.NOT_PAIRED) {
            overlayView.setImageResource(R.drawable.ic_lock);
            overlayView.setAlpha(1.0f);
            overlayView.setVisibility(View.VISIBLE);
        }
        else {
            overlayView.setVisibility(View.GONE);
        }
    }
}
