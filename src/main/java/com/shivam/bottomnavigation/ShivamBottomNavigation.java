package com.shivam.bottomnavigation;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import com.shivam.bottomnavigation.R;

import java.util.ArrayList;
import java.util.List;

public class ShivamBottomNavigation extends FrameLayout {

    public interface OnItemSelectedListener {
        void onItemSelected(int itemId);
    }

    private static final long ANIMATION_DURATION = 200L;
    private static final long ITEM_EXPANSION_DURATION = 250L;
    private static final float INDICATOR_STRETCH_FACTOR = 0.15f;

    private FrameLayout container;
    private LinearLayout itemsContainer;
    private View indicator;

    private final List<View> itemViews = new ArrayList<>();
    private final List<ImageView> itemIcons = new ArrayList<>();
    private final List<TextView> itemTitles = new ArrayList<>();
    private final List<MenuItem> menuItems = new ArrayList<>();

    private OnItemSelectedListener listener;

    private int selectedItemId = View.NO_ID;
    private int selectedPosition = -1;

    private int menuResource;

    private int iconSize;
    private int iconColor;
    private int selectedIconColor;

    private int textSize;
    private int textColor;
    private int selectedTextColor;

    // 0 = none, 1 = selected, 2 = all
    private int textVisibility = 1;

    private int barColor;
    private float barRadius;
    private Drawable barBackground;

    private int indicatorColor;
    private float indicatorRadius;
    private float indicatorAlpha = 1f;
    private Drawable indicatorBackground;

    private boolean animationEnabled = true;
    private boolean liquidGlassEffectEnabled = true;
    private boolean indicatorInitialized = false;

    private int indicatorMarginStart;
    private int indicatorMarginTop;
    private int indicatorMarginEnd;
    private int indicatorMarginBottom;

    private int indicatorPaddingStart;
    private int indicatorPaddingTop;
    private int indicatorPaddingEnd;
    private int indicatorPaddingBottom;

    private static final int ITEM_WIDTH_DP = 68;

    private ValueAnimator itemWeightAnimator;
    private ValueAnimator indicatorAnimator;

    private boolean pendingRestore;
    private int restoredItemId = View.NO_ID;
    private int restoredPosition = -1;

    private static final float SELECTED_ITEM_WEIGHT = 1.8f;
    private static final float NORMAL_ITEM_WEIGHT = 1.0f;
    private static final int EDGE_ITEM_PADDING_DP = 14;

    public ShivamBottomNavigation(Context context) {
        super(context);
        init(context, null);
    }

    public ShivamBottomNavigation(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public ShivamBottomNavigation(Context context, AttributeSet attrs,
                                  int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(Context context, AttributeSet attrs) {

        iconSize = dp(24);
        textSize = sp(12);

        iconColor = Color.GRAY;
        selectedIconColor = Color.WHITE;

        textColor = Color.GRAY;
        selectedTextColor = Color.WHITE;

        barColor = Color.parseColor("#191919");
        barRadius = dp(32);

        indicatorColor = Color.parseColor("#E83E8C");
        indicatorRadius = dp(100);

        readAttributes(context, attrs);

        createNavigationView(context);

        updateBarBackground();

        if (menuResource != 0) {
            setMenu(menuResource);
        }
    }

    private void readAttributes(Context context, AttributeSet attrs) {

        if (attrs == null) return;

        TypedArray a = context.obtainStyledAttributes(
                attrs,
                R.styleable.CustomBottomNavigation
        );

        menuResource = a.getResourceId(
                R.styleable.CustomBottomNavigation_cbnMenu, 0
        );

        iconSize = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIconSize,
                dp(24)
        );

        iconColor = a.getColor(
                R.styleable.CustomBottomNavigation_cbnIconColor,
                Color.GRAY
        );

        selectedIconColor = a.getColor(
                R.styleable.CustomBottomNavigation_cbnSelectedIconColor,
                Color.WHITE
        );

        textSize = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnTextSize,
                sp(12)
        );

        textColor = a.getColor(
                R.styleable.CustomBottomNavigation_cbnTextColor,
                Color.GRAY
        );

        selectedTextColor = a.getColor(
                R.styleable.CustomBottomNavigation_cbnSelectedTextColor,
                Color.WHITE
        );

        textVisibility = a.getInt(
                R.styleable.CustomBottomNavigation_cbnTextVisibility,
                1
        );

        barColor = a.getColor(
                R.styleable.CustomBottomNavigation_cbnBarColor,
                barColor
        );

        barRadius = a.getDimension(
                R.styleable.CustomBottomNavigation_cbnBarRadius,
                barRadius
        );

        barBackground = a.getDrawable(
                R.styleable.CustomBottomNavigation_cbnBarBackground
        );

        indicatorColor = a.getColor(
                R.styleable.CustomBottomNavigation_cbnIndicatorColor,
                indicatorColor
        );

        indicatorRadius = a.getDimension(
                R.styleable.CustomBottomNavigation_cbnIndicatorRadius,
                indicatorRadius
        );

        indicatorAlpha = a.getFloat(
                R.styleable.CustomBottomNavigation_cbnIndicatorAlpha,
                1f
        );

        indicatorBackground = a.getDrawable(
                R.styleable.CustomBottomNavigation_cbnIndicatorBackground
        );

        animationEnabled = a.getBoolean(
                R.styleable.CustomBottomNavigation_cbnAnimationEnabled,
                true
        );

        liquidGlassEffectEnabled = a.getBoolean(
                R.styleable.CustomBottomNavigation_cbnLiquidGlassEffect,
                true
        );

        indicatorMarginStart = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorMarginStart, 0
        );

        indicatorMarginTop = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorMarginTop, 0
        );

        indicatorMarginEnd = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorMarginEnd, 0
        );

        indicatorMarginBottom = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorMarginBottom, 0
        );

        indicatorPaddingStart = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorPaddingStart, 0
        );

        indicatorPaddingTop = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorPaddingTop, 0
        );

        indicatorPaddingEnd = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorPaddingEnd, 0
        );

        indicatorPaddingBottom = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIndicatorPaddingBottom, 0
        );

        a.recycle();
    }

    private void createNavigationView(Context context) {

        setClipChildren(false);
        setClipToPadding(false);

        container = new FrameLayout(context);
        container.setClipChildren(false);
        container.setClipToPadding(false);


        addView(container, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT
        ));

        // Indicator behind navigation items.
        indicator = new View(context);
        indicator.setClickable(false);
        indicator.setFocusable(false);
        indicator.setVisibility(View.INVISIBLE);

        FrameLayout.LayoutParams indicatorParams =
                new FrameLayout.LayoutParams(
                        0,
                        LayoutParams.MATCH_PARENT,
                        Gravity.TOP | Gravity.START
                );

        container.addView(indicator, indicatorParams);

        updateIndicatorBackground();

        // Navigation items.
        itemsContainer = new LinearLayout(context);
        itemsContainer.setOrientation(LinearLayout.HORIZONTAL);
        itemsContainer.setGravity(Gravity.CENTER_VERTICAL);
        itemsContainer.setClipChildren(false);
        itemsContainer.setClipToPadding(false);
        // Keep the item layout full-width. The indicator uses these bounds directly.
        itemsContainer.setPadding(0, 0, 0, 0);

        container.addView(itemsContainer, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT
        ));
    }

    // ---------------------------------------------------------
    // MENU
    // ---------------------------------------------------------

    public void setMenu(int menuRes) {

        menuResource = menuRes;

        if (menuRes == 0) return;

        cancelSelectionAnimations();

        itemsContainer.removeAllViews();

        itemViews.clear();
        itemIcons.clear();
        itemTitles.clear();
        menuItems.clear();

        selectedPosition = -1;
        selectedItemId = View.NO_ID;
        indicatorInitialized = false;

        indicator.setVisibility(View.INVISIBLE);

        PopupMenu popupMenu = new PopupMenu(getContext(), this);
        Menu menu = popupMenu.getMenu();

        MenuInflater inflater = new MenuInflater(getContext());
        inflater.inflate(menuRes, menu);

        for (int i = 0; i < menu.size(); i++) {

            MenuItem menuItem = menu.getItem(i);

            if (!menuItem.isVisible()) continue;

            menuItems.add(menuItem);

            createMenuItem(menuItem, menuItems.size() - 1);
        }

        if (!menuItems.isEmpty()) {
            if (pendingRestore) {
                applyPendingRestoredSelection();
            } else {
                selectItem(0, false, false);
            }
        }


    }

    /**
     * Returns a newly inflated Menu instance for the configured menu resource.
     * Mutating this returned Menu does not update the already-rendered navigation items.
     */
    public Menu getMenu() {
        PopupMenu popupMenu = new PopupMenu(getContext(), this);
        Menu menu = popupMenu.getMenu();
        if (menuResource != 0) {
            new MenuInflater(getContext()).inflate(menuResource, menu);
        }
        return menu;
    }

    private void createMenuItem(MenuItem menuItem, int position) {

        Context context = getContext();

        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setClickable(menuItem.isEnabled());
        item.setFocusable(menuItem.isEnabled());

        item.setContentDescription(menuItem.getTitle());

        LinearLayout.LayoutParams itemParams =
                new LinearLayout.LayoutParams(
                        0,
                        LayoutParams.MATCH_PARENT,
                        NORMAL_ITEM_WEIGHT
                );

        itemsContainer.addView(item, itemParams);

        // Icon.
        ImageView icon = new ImageView(context);

        Drawable iconDrawable = menuItem.getIcon();

        if (iconDrawable != null) {
            icon.setImageDrawable(iconDrawable.mutate());
        }

        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(
                        iconSize,
                        iconSize
                );

        item.addView(icon, iconParams);

        // Title.
        TextView title = new TextView(context);

        title.setText(menuItem.getTitle());

        title.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                textSize
        );

        title.setSingleLine(true);
        title.setGravity(Gravity.CENTER);
        title.setIncludeFontPadding(false);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);

        LinearLayout.LayoutParams titleParams =
                new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT,
                        LayoutParams.WRAP_CONTENT
                );

        titleParams.topMargin = dp(2);

        item.addView(title, titleParams);

        itemViews.add(item);

        // Keep the indicator aligned with the real selected-item bounds
        // whenever weighted layout changes during the expansion animation.
        item.addOnLayoutChangeListener((view, left, top, right, bottom,
                                        oldLeft, oldTop, oldRight, oldBottom) -> {
            if (position == selectedPosition && indicatorAnimator == null
                    && itemWeightAnimator != null) {
                updateIndicatorFromSelectedItem();
            }
        });

        itemIcons.add(icon);
        itemTitles.add(title);




        // iOS 26-inspired Liquid Glass interaction: pointer hover and touch press.
        item.setOnHoverListener((view, event) -> {
            if (!liquidGlassEffectEnabled) return false;

            if (event.getAction() == MotionEvent.ACTION_HOVER_ENTER) {
                setItemGlassState(view, true);
            } else if (event.getAction() == MotionEvent.ACTION_HOVER_EXIT) {
                setItemGlassState(view, false);
            }
            return false;
        });

        // Track the complete touch gesture so the glass highlight and indicator
        // can follow the finger across neighboring navigation items while held.
        item.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                updateDraggedItem(position);
                return true;
            }

            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                int targetPosition = findItemAtScreenPoint(event.getRawX(), event.getRawY());
                if (targetPosition >= 0) updateDraggedItem(targetPosition);
                return true;
            }

            if (event.getAction() == MotionEvent.ACTION_UP) {
                int targetPosition = findItemAtScreenPoint(event.getRawX(), event.getRawY());
                if (targetPosition >= 0) {
                    updateDraggedItem(targetPosition);
                    itemViews.get(targetPosition).performClick();
                } else {
                    resetDraggedItem();
                }
                return true;
            }

            if (event.getAction() == MotionEvent.ACTION_CANCEL) {
                resetDraggedItem();
                return true;
            }

            return true;
        });

        item.setOnClickListener(v -> {

            if (selectedPosition == position) return;

            selectItem(position, true, true);
        });

        updateItemStyle(position, false);
    }

    private int findItemAtScreenPoint(float screenX, float screenY) {
        int[] location = new int[2];
        for (int i = 0; i < itemViews.size(); i++) {
            View item = itemViews.get(i);
            item.getLocationOnScreen(location);
            float left = location[0];
            float top = location[1];
            if (screenX >= left && screenX < left + item.getWidth()
                    && screenY >= top && screenY < top + item.getHeight()) {
                return i;
            }
        }
        return -1;
    }

    private void updateDraggedItem(int position) {
        if (position < 0 || position >= itemViews.size()) return;

        // Remove the pressed glass state from the previous item.
        for (int i = 0; i < itemViews.size(); i++) {
            if (i != position && itemViews.get(i).isPressed()) {
                itemViews.get(i).setPressed(false);
                setItemGlassState(itemViews.get(i), false);
            }
        }

        View hoveredItem = itemViews.get(position);
        hoveredItem.setPressed(true);
        setItemGlassState(hoveredItem, true);

        // Preview the indicator under the finger without changing selection yet.
        IndicatorBounds bounds = getIndicatorBounds(hoveredItem);
        if (bounds != null) setIndicatorBounds(bounds.x, bounds.width, bounds.height);
    }

    private void resetDraggedItem() {
        for (View item : itemViews) {
            item.setPressed(false);
            setItemGlassState(item, false);
        }
        updateIndicatorFromSelectedItem();
    }

    /**
     * Applies a lightweight translucent highlight and lift while an item is
     * hovered by a mouse/stylus or pressed by touch. This is a native Android
     * approximation of the iOS Liquid Glass interaction, not a live refractive blur.
     */
    private void setItemGlassState(View item, boolean active) {
        if (!liquidGlassEffectEnabled || item == null) return;

        item.animate().cancel();
        if (active) {
            GradientDrawable glass = new GradientDrawable();
            glass.setColor(Color.argb(34, 255, 255, 255));
            glass.setCornerRadius(dp(22));
            glass.setStroke(dp(1), Color.argb(72, 255, 255, 255));
            item.setBackground(glass);
            item.animate()
                    .scaleX(1.035f)
                    .scaleY(1.035f)
                    .translationZ(dp(4))
                    .setDuration(150L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            item.setBackground(null);
            item.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .translationZ(0f)
                    .setDuration(180L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    // ---------------------------------------------------------
    // SELECTION
    // ---------------------------------------------------------

    private void selectItem(int position,
                            boolean animate,
                            boolean notifyListener) {

        if (position < 0 || position >= itemViews.size()) return;

        // Stop both phases before changing the selected position. This preserves
        // the current visual widths/indicator position as the next animation start.
        cancelSelectionAnimations();

        selectedPosition = position;
        selectedItemId = menuItems.get(position).getItemId();
        updateEdgeItemPadding(position);

        for (int i = 0; i < itemViews.size(); i++) {
            boolean selected = i == position;

            itemViews.get(i).setSelected(selected);
            itemIcons.get(i).setSelected(selected);
            itemIcons.get(i).refreshDrawableState();

            updateItemStyle(i, selected);
        }

        animateItemSelection(position, animate);

        if (notifyListener && listener != null) {
            listener.onItemSelected(selectedItemId);
        }
    }

    private void updateItemStyle(int position, boolean selected) {

        ImageView icon = itemIcons.get(position);
        TextView title = itemTitles.get(position);

        int[][] states = new int[][] {
                new int[] { android.R.attr.state_selected },
                new int[] {}
        };

        int[] colors = new int[] {
                selectedIconColor,
                iconColor
        };

        icon.setImageTintList(
                new ColorStateList(states, colors)
        );

        title.setTextColor(
                selected ? selectedTextColor : textColor
        );

        if (textVisibility == 0) {

            title.setVisibility(View.GONE);

        } else if (textVisibility == 1) {

            title.setVisibility(
                    selected ? View.VISIBLE : View.GONE
            );

        } else {

            title.setVisibility(View.VISIBLE);
        }
    }

    // ---------------------------------------------------------
    // ITEM WIDTH + INDICATOR
    // ---------------------------------------------------------

    /**
     * Selection runs in two phases: move the indicator to the target item's
     * current bounds, then animate the selected/unselected item weights.
     */
    private void animateItemSelection(int position, boolean animate) {
        if (position < 0 || position >= itemViews.size()) return;

        animateIndicatorToSelectedItem(
                () -> animateItemWeights(position, animate),
                animate
        );
    }

    private void animateIndicatorToSelectedItem(Runnable onFinished,
                                                  boolean animate) {
        if (selectedPosition < 0 || selectedPosition >= itemViews.size()) {
            if (onFinished != null) onFinished.run();
            return;
        }

        View target = itemViews.get(selectedPosition);
        if (!target.isLaidOut() || container.getHeight() <= 0) {
            updateIndicatorFromSelectedItem();
            if (onFinished != null) onFinished.run();
            return;
        }

        IndicatorBounds bounds = getIndicatorBounds(target);
        if (bounds == null) {
            if (onFinished != null) onFinished.run();
            return;
        }

        if (!animate || !animationEnabled || !indicatorInitialized) {
            setIndicatorBounds(bounds.x, bounds.width, bounds.height);
            if (onFinished != null) onFinished.run();
            return;
        }

        float startX = indicator.getTranslationX();
        int currentWidth = ((FrameLayout.LayoutParams) indicator.getLayoutParams()).width;
        if (currentWidth <= 0) currentWidth = bounds.width;

        final float fromCenter = startX + currentWidth / 2f;
        final float toCenter = bounds.x + bounds.width / 2f;
        final float fromWidth = currentWidth;
        final float toWidth = bounds.width;
        final float travelDistance = Math.abs(toCenter - fromCenter);

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        indicatorAnimator = animator;
        animator.setDuration(ANIMATION_DURATION);
        animator.setInterpolator(new DecelerateInterpolator(1.5f));
        animator.addUpdateListener(valueAnimator -> {
            if (indicatorAnimator != animator) return;

            float fraction = (float) valueAnimator.getAnimatedValue();
            float center = fromCenter + (toCenter - fromCenter) * fraction;
            float baseWidth = fromWidth + (toWidth - fromWidth) * fraction;

            // Add a subtle pill-like stretch while travelling, then let it
            // settle back to its exact target shape at the end of the slide.
            float stretch = Math.min(baseWidth * INDICATOR_STRETCH_FACTOR,
                    travelDistance * 0.08f)
                    * (float) Math.sin(Math.PI * fraction);

            int width = Math.max(1, Math.round(baseWidth + stretch));
            float x = center - width / 2f;
            setIndicatorBounds(x, width, bounds.height);
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (indicatorAnimator != animator) return;
                setIndicatorBounds(bounds.x, bounds.width, bounds.height);
                indicatorAnimator = null;
                if (onFinished != null) onFinished.run();
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                if (indicatorAnimator == animator) indicatorAnimator = null;
            }
        });
        animator.start();
    }

    private void animateItemWeights(int position, boolean animate) {
        if (position < 0 || position >= itemViews.size()) return;

        final int count = itemViews.size();
        final float[] startWeights = new float[count];
        final float[] endWeights = new float[count];

        for (int i = 0; i < count; i++) {
            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams) itemViews.get(i).getLayoutParams();

            startWeights[i] = params.weight > 0f
                    ? params.weight
                    : NORMAL_ITEM_WEIGHT;
            endWeights[i] = (i == position)
                    ? SELECTED_ITEM_WEIGHT
                    : NORMAL_ITEM_WEIGHT;
        }

        if (!animate || !animationEnabled || !itemsContainer.isLaidOut()) {
            applyItemWeights(endWeights);
            itemsContainer.requestLayout();
            itemsContainer.post(this::updateIndicatorFromSelectedItem);
            return;
        }

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        itemWeightAnimator = animator;
        animator.setDuration(ITEM_EXPANSION_DURATION);
        animator.setInterpolator(new DecelerateInterpolator(1.5f));

        animator.addUpdateListener(valueAnimator -> {
            if (itemWeightAnimator != animator) return;

            float progress = (float) valueAnimator.getAnimatedValue();
            float[] currentWeights = new float[count];
            for (int i = 0; i < count; i++) {
                currentWeights[i] = startWeights[i]
                        + (endWeights[i] - startWeights[i]) * progress;
            }
            applyItemWeights(currentWeights);
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (itemWeightAnimator != animator) return;
                applyItemWeights(endWeights);
                itemWeightAnimator = null;
                itemsContainer.post(ShivamBottomNavigation.this::updateIndicatorFromSelectedItem);
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                if (itemWeightAnimator == animator) itemWeightAnimator = null;
            }
        });
        animator.start();
    }

    private void cancelSelectionAnimations() {
        ValueAnimator indicator = indicatorAnimator;
        indicatorAnimator = null;
        if (indicator != null) indicator.cancel();

        ValueAnimator weights = itemWeightAnimator;
        itemWeightAnimator = null;
        if (weights != null) weights.cancel();
    }

    private static final class IndicatorBounds {
        final float x;
        final int width;
        final int height;

        IndicatorBounds(float x, int width, int height) {
            this.x = x;
            this.width = width;
            this.height = height;
        }
    }

    private IndicatorBounds getIndicatorBounds(View selectedView) {
        if (selectedView == null || selectedView.getWidth() <= 0
                || container == null || container.getHeight() <= 0) {
            return null;
        }

        boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int leftMargin = rtl ? indicatorMarginEnd : indicatorMarginStart;
        int rightMargin = rtl ? indicatorMarginStart : indicatorMarginEnd;

        int width = selectedView.getWidth() - leftMargin - rightMargin;
        int height = container.getHeight()
                - indicatorMarginTop - indicatorMarginBottom;
        if (width <= 0 || height <= 0) return null;

        float x = itemsContainer.getLeft() + selectedView.getLeft() + leftMargin;
        return new IndicatorBounds(x, width, height);
    }

    private void setIndicatorBounds(float x, int width, int height) {
        if (width <= 0 || height <= 0) return;

        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) indicator.getLayoutParams();

        boolean changed = params.width != width
                || params.height != height
                || params.topMargin != indicatorMarginTop
                || params.gravity != (Gravity.TOP | Gravity.LEFT);

        params.width = width;
        params.height = height;
        params.leftMargin = 0;
        params.rightMargin = 0;
        params.topMargin = indicatorMarginTop;
        params.gravity = Gravity.TOP | Gravity.LEFT;

        if (changed) indicator.setLayoutParams(params);
        indicator.setTranslationX(x);
        indicator.setTranslationY(0f);
        indicator.setVisibility(View.VISIBLE);
        indicatorInitialized = true;
    }

    private void applyItemWeights(float[] weights) {

        int count = Math.min(itemViews.size(), weights.length);

        for (int i = 0; i < count; i++) {
            View item = itemViews.get(i);

            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams) item.getLayoutParams();

            if (params.width != 0 || params.weight != weights[i]) {
                params.width = 0;
                params.weight = weights[i];
                item.setLayoutParams(params);
            }
        }
    }


    /**
     * Positions the indicator from the selected item's real measured bounds.
     * This avoids rounding errors caused by calculating weighted widths manually.
     */
    private void updateIndicatorFromSelectedItem() {
        if (selectedPosition < 0 || selectedPosition >= itemViews.size()) return;
        if (indicatorAnimator != null) return;

        IndicatorBounds bounds = getIndicatorBounds(itemViews.get(selectedPosition));
        if (bounds != null) setIndicatorBounds(bounds.x, bounds.width, bounds.height);
    }


    // ---------------------------------------------------------
    // BACKGROUNDS
    // ---------------------------------------------------------

    private void updateBarBackground() {

        if (barBackground != null) {

            Drawable drawable = barBackground.getConstantState() != null
                    ? barBackground.getConstantState()
                    .newDrawable(getResources()).mutate()
                    : barBackground.mutate();

            setBackground(drawable);

        } else {

            GradientDrawable drawable = new GradientDrawable();

            drawable.setColor(barColor);
            drawable.setCornerRadius(barRadius);

            setBackground(drawable);
        }

        setClipToOutline(true);
    }

    private void updateIndicatorBackground() {

        if (indicator == null) return;

        Drawable drawable;

        if (indicatorBackground != null) {

            drawable = indicatorBackground.getConstantState() != null
                    ? indicatorBackground.getConstantState()
                    .newDrawable(getResources()).mutate()
                    : indicatorBackground.mutate();

        } else {

            GradientDrawable shape = new GradientDrawable();

            shape.setColor(indicatorColor);
            shape.setAlpha(50);
            shape.setCornerRadius(indicatorRadius);

            drawable = shape;
        }

        boolean isRtl =
                getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;

        int left = isRtl
                ? indicatorPaddingEnd
                : indicatorPaddingStart;

        int right = isRtl
                ? indicatorPaddingStart
                : indicatorPaddingEnd;

        InsetDrawable insetDrawable = new InsetDrawable(
                drawable,
                left,
                indicatorPaddingTop,
                right,
                indicatorPaddingBottom
        );

        indicator.setBackground(insetDrawable);
        indicator.setAlpha(indicatorAlpha);
    }

    private void updateEdgeItemPadding(int selectedPosition) {

        int count = itemViews.size();
        if (count < 2) return;

        int padding = dp(EDGE_ITEM_PADDING_DP);

        boolean isFirstSelected = selectedPosition == 0;
        boolean isLastSelected = selectedPosition == count - 1;

        for (int i = 0; i < count; i++) {

            View item = itemViews.get(i);

            int startPadding = 0;
            int endPadding = 0;

            // First item selected: last item gets end padding.
            if (isFirstSelected && i == count - 1) {
                endPadding = padding;
            }

            // Last item selected: first item gets start padding.
            else if (isLastSelected && i == 0) {
                startPadding = padding;
            }

            // Middle item selected: both edge items get padding.
            else if (!isFirstSelected && !isLastSelected) {

                if (i == 0) {
                    startPadding = padding;
                }

                if (i == count - 1) {
                    endPadding = padding;
                }
            }

            if (getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) {
                item.setPadding(endPadding, 0, startPadding, 0);
            } else {
                item.setPadding(startPadding, 0, endPadding, 0);
            }
        }
    }

    // ---------------------------------------------------------
    // PUBLIC METHODS
    // ---------------------------------------------------------

    public void setOnItemSelectedListener(
            OnItemSelectedListener listener) {

        this.listener = listener;
    }

    public void setSelectedItemId(int itemId) {

        for (int i = 0; i < menuItems.size(); i++) {

            if (menuItems.get(i).getItemId() == itemId) {

                selectItem(i, true, false);
                return;
            }
        }
    }

    public int getSelectedItemId() {
        return selectedItemId;
    }

    /** Returns the currently selected menu position, or -1 when nothing is selected. */
    public int getSelectedItemPosition() {
        return selectedPosition;
    }

    /** Selects a menu item by its zero-based position. */
    public void setSelectedItemPosition(int position) {
        selectItem(position, true, false);
    }

    public void setAnimationEnabled(boolean enabled) {
        animationEnabled = enabled;
    }

    /** Enables or disables the Liquid Glass-style hover and touch feedback. */
    public void setLiquidGlassEffectEnabled(boolean enabled) {
        liquidGlassEffectEnabled = enabled;
        if (!enabled) {
            for (View item : itemViews) {
                item.animate().cancel();
                item.setBackground(null);
                item.setScaleX(1f);
                item.setScaleY(1f);
                item.setTranslationZ(0f);
            }
        }
    }

    public void setIconSize(int sizeDp) {

        iconSize = dp(sizeDp);

        for (ImageView icon : itemIcons) {

            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams)
                            icon.getLayoutParams();

            params.width = iconSize;
            params.height = iconSize;

            icon.setLayoutParams(params);
        }
    }

    public void setTextVisibility(int visibility) {

        // 0 = none, 1 = selected, 2 = all
        textVisibility = visibility;

        for (int i = 0; i < itemTitles.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setBarColor(int color) {

        barColor = color;
        barBackground = null;

        updateBarBackground();
    }

    public void setIndicatorColor(int color) {

        indicatorColor = color;
        indicatorBackground = null;

        updateIndicatorBackground();
    }

    public void setIndicatorBackground(Drawable drawable) {

        indicatorBackground = drawable;
        updateIndicatorBackground();
    }

    public void setBarBackground(Drawable drawable) {

        barBackground = drawable;
        updateBarBackground();
    }

    public int getItemCount() {
        return menuItems.size();
    }

    public void setTextColor(int color) {

        textColor = color;

        for (int i = 0; i < itemTitles.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setSelectedTextColor(int color) {

        selectedTextColor = color;

        for (int i = 0; i < itemTitles.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setIconColor(int color) {

        iconColor = color;

        for (int i = 0; i < itemIcons.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setSelectedIconColor(int color) {

        selectedIconColor = color;

        for (int i = 0; i < itemIcons.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h,
                                 int oldw, int oldh) {

        super.onSizeChanged(w, h, oldw, oldh);

        if (w != oldw || h != oldh) {
            cancelSelectionAnimations();

            if (selectedPosition >= 0 && !itemViews.isEmpty()) {

                float[] weights = new float[itemViews.size()];

                for (int i = 0; i < itemViews.size(); i++) {
                    weights[i] = (i == selectedPosition)
                            ? SELECTED_ITEM_WEIGHT
                            : NORMAL_ITEM_WEIGHT;
                }

                applyItemWeights(weights);

                itemsContainer.post(this::updateIndicatorFromSelectedItem);
            }
        }
    }

    private int dp(float value) {

        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }

    private int sp(float value) {

        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                value,
                getResources().getDisplayMetrics()
        );
    }


    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int itemCount = menuItems.size();

        int desiredWidth = dp(ITEM_WIDTH_DP * itemCount)
                + getPaddingLeft() + getPaddingRight();

        int desiredHeight = Math.max(
                dp(56),
                iconSize + (textVisibility == 0 ? 0 : textSize + dp(14))
                        + getPaddingTop() + getPaddingBottom()
        );

        desiredWidth = Math.max(desiredWidth, getSuggestedMinimumWidth());
        desiredHeight = Math.max(desiredHeight, getSuggestedMinimumHeight());

        int measuredWidth = resolveSize(desiredWidth, widthMeasureSpec);
        int measuredHeight = resolveSize(desiredHeight, heightMeasureSpec);

        super.onMeasure(
                MeasureSpec.makeMeasureSpec(measuredWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(measuredHeight, MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        Parcelable superState = super.onSaveInstanceState();
        SavedState state = new SavedState(superState);
        state.selectedItemId = selectedItemId;
        state.selectedPosition = selectedPosition;
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }

        SavedState savedState = (SavedState) state;
        super.onRestoreInstanceState(savedState.getSuperState());

        restoredItemId = savedState.selectedItemId;
        restoredPosition = savedState.selectedPosition;
        pendingRestore = true;

        if (!menuItems.isEmpty()) applyPendingRestoredSelection();
    }

    private void applyPendingRestoredSelection() {
        if (!pendingRestore || menuItems.isEmpty()) return;

        int position = -1;
        if (restoredItemId != View.NO_ID) {
            for (int i = 0; i < menuItems.size(); i++) {
                if (menuItems.get(i).getItemId() == restoredItemId) {
                    position = i;
                    break;
                }
            }
        }

        if (position < 0 && restoredPosition >= 0
                && restoredPosition < menuItems.size()) {
            position = restoredPosition;
        }

        pendingRestore = false;
        if (position >= 0) {
            selectItem(position, false, false);
        } else if (!menuItems.isEmpty()) {
            selectItem(0, false, false);
        }
    }

    static class SavedState extends BaseSavedState {
        int selectedItemId;
        int selectedPosition;

        SavedState(Parcelable superState) {
            super(superState);
        }

        private SavedState(Parcel in) {
            super(in);
            selectedItemId = in.readInt();
            selectedPosition = in.readInt();
        }

        @Override
        public void writeToParcel(Parcel out, int flags) {
            super.writeToParcel(out, flags);
            out.writeInt(selectedItemId);
            out.writeInt(selectedPosition);
        }

        public static final Parcelable.Creator<SavedState> CREATOR =
                new Parcelable.Creator<SavedState>() {
                    @Override
                    public SavedState createFromParcel(Parcel in) {
                        return new SavedState(in);
                    }

                    @Override
                    public SavedState[] newArray(int size) {
                        return new SavedState[size];
                    }
                };
    }

}
