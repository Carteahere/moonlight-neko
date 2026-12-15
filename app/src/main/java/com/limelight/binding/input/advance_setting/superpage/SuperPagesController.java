package com.limelight.binding.input.advance_setting.superpage;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.limelight.R;

public class SuperPagesController {

    public enum BoxPosition{
        Right,
        Left
    }

    private BoxPosition boxPosition = BoxPosition.Right;
    private SuperPageLayout.DoubleFingerSwipeListener rightListener;
    private SuperPageLayout.DoubleFingerSwipeListener leftListener;
    private SuperPageLayout pageNull;
    private SuperPageLayout pageNow;

    private FrameLayout superPagesBox;
    private Context context;

    private SuperPageLayout openingPage;
    private SuperPageLayout closingPage;

    public SuperPagesController(FrameLayout superPagesBox, Context context) {
        this.superPagesBox = superPagesBox;
        this.context = context;
        rightListener = new SuperPageLayout.DoubleFingerSwipeListener() {
            @Override
            public void onRightSwipe() {
            }

            @Override
            public void onLeftSwipe() {
                setPosition(BoxPosition.Left);
            }
        };
        leftListener = new SuperPageLayout.DoubleFingerSwipeListener() {
            @Override
            public void onRightSwipe() {
                setPosition(BoxPosition.Right);
            }

            @Override
            public void onLeftSwipe() {
            }
        };
        pageNull = (SuperPageLayout) LayoutInflater.from(context).inflate(R.layout.page_null,null);
        pageNow = pageNull;
    }

    public SuperPageLayout getPageNull(){
        return pageNull;
    }

    public SuperPageLayout getPageNow(){return pageNow;}

    public void setPosition(BoxPosition position){

        if (openingPage != null){
            openingPage.endAnimator();
        }
        if (closingPage != null){
            closingPage.endAnimator();
        }

        float previousPosition = getVisiblePosition(pageNow);
        boxPosition = position;
        float nextPosition = getVisiblePosition(pageNow);
        openingPage = pageNow;
        pageNow.startAnimator(previousPosition,nextPosition,new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                pageNow.setX(nextPosition);
                SuperPageLayout.DoubleFingerSwipeListener doubleFingerSwipeListener = boxPosition == BoxPosition.Right ? rightListener : leftListener;
                pageNow.setDoubleFingerSwipeListener(doubleFingerSwipeListener);
                openingPage = null;
            }
        });
    }

    public void openNewPage(SuperPageLayout pageNew){
        if (pageNew == pageNow) return;

        if (pageNow != pageNull && pageNew == pageNull && pagesClosedListener != null){
            pagesClosedListener.onPagesClosed();
        }

        if (closingPage != null){
            closingPage.endAnimator();
        }
        if (openingPage != null){
            openingPage.endAnimator();
        }

        closingPage = pageNow;
        float closingPagePreviousPosition = getVisiblePosition(closingPage);
        float closingPageNextPosition = getHidePosition(closingPage);
        closingPage.startAnimator(closingPagePreviousPosition, closingPageNextPosition,new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                closingPage.setX(closingPageNextPosition);
                superPagesBox.removeView(closingPage);

                closingPage = null;
            }
        });

        openingPage = pageNew;
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(getPageWidth(openingPage), ViewGroup.LayoutParams.MATCH_PARENT);
        layoutParams.topMargin = dpToPx(20);
        layoutParams.bottomMargin = dpToPx(20);
        superPagesBox.addView(openingPage,layoutParams);
        openingPage.setDoubleFingerSwipeListener(boxPosition == BoxPosition.Right ? rightListener : leftListener);
        float previousPosition = getHidePosition(openingPage);
        float nextPosition = getVisiblePosition(openingPage);
        openingPage.setX(previousPosition);

        openingPage.startAnimator(previousPosition,nextPosition,new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                openingPage.setX(nextPosition);
                openingPage = null;
            }
        });

        pageNew.setLastPage(pageNow);
        pageNow = pageNew;
    }

    /**
     * 保持侧滑面板展开，用新页面直接替换当前页面（无关闭/开启动画）。
     * 用于在面板内切换摇杆、十字键类型后刷新页面结构。
     */
    public void replacePageInPlace(SuperPageLayout pageNew){
        if (pageNew == null || pageNew == pageNow) {
            return;
        }
        if (pageNow == null || pageNow == pageNull){
            openNewPage(pageNew);
            return;
        }

        if (closingPage != null){
            closingPage.endAnimator();
            closingPage = null;
        }
        if (openingPage != null){
            openingPage.endAnimator();
            openingPage = null;
        }

        SuperPageLayout pageOld = pageNow;
        float position = getVisiblePosition(pageNew);

        superPagesBox.removeView(pageOld);

        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(getPageWidth(pageNew), ViewGroup.LayoutParams.MATCH_PARENT);
        layoutParams.topMargin = dpToPx(20);
        layoutParams.bottomMargin = dpToPx(20);
        superPagesBox.addView(pageNew, layoutParams);
        pageNew.setDoubleFingerSwipeListener(boxPosition == BoxPosition.Right ? rightListener : leftListener);
        pageNew.setX(position);
        pageNew.setLastPage(pageOld.getLastPage());

        pageNow = pageNew;
    }

    public interface PagesClosedListener {
        void onPagesClosed();
    }

    private PagesClosedListener pagesClosedListener;

    public void setPagesClosedListener(PagesClosedListener listener){
        pagesClosedListener = listener;
    }

    public void returnOperation(){
        pageNow.pageReturn();
    }

    private int getPageWidth(SuperPageLayout page) {
        int tagWidth = Integer.parseInt(page.getTag().toString());
        if (tagWidth == 0) {
            return 0;
        }
        int width = Math.max(dpToPx(tagWidth), dpToPx(300));
        if (superPagesBox.getWidth() > 0) {
            width = Math.min(width, superPagesBox.getWidth() - dpToPx(40));
        }
        return width;
    }

    private int getHidePosition(SuperPageLayout page){
        if (boxPosition == BoxPosition.Right){
            return superPagesBox.getWidth();
        } else {
            return - getPageWidth(page);
        }
    }

    private int getVisiblePosition(SuperPageLayout page){
        if (boxPosition == BoxPosition.Right){
            return superPagesBox.getWidth() - dpToPx(20) - getPageWidth(page);
        } else {
            return dpToPx(20);
        }
    }

    private int dpToPx(int dp){
        return (int) (dp * context.getResources().getDisplayMetrics().density);
    }
}
