package com.shivam.bottomnavigation;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.LinearInterpolator;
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

    /** Automatically adapts Black & White defaults to system Light/Dark mode. */
    public static final int THEME_AUTO = 0;
    /** Light Black & White default theme (white bar, black accents). */
    public static final int THEME_LIGHT = 1;
    /** Dark Black & White default theme (black bar, white accents). */
    public static final int THEME_DARK = 2;

    private static final long SELECTION_ANIMATION_DURATION = 420L;
    private static final float INDICATOR_STRETCH_FACTOR = 0.22f;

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
    private int themeMode = THEME_AUTO;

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
    private int barStrokeWidth;
    private int barStrokeColor;
    private Drawable barBackground;

    private int indicatorColor;
    private float indicatorRadius;
    private float indicatorAlpha = 1f;
    private Drawable indicatorBackground;

    private boolean hasCustomIconColor = false;
    private boolean hasCustomSelectedIconColor = false;
    private boolean hasCustomTextColor = false;
    private boolean hasCustomSelectedTextColor = false;
    private boolean hasCustomBarColor = false;
    private boolean hasCustomBarStrokeColor = false;
    private boolean hasCustomIndicatorColor = false;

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

    private ValueAnimator selectionAnimator;

    private boolean pendingRestore;
    private int restoredItemId = View.NO_ID;
    private int restoredPosition = -1;

    private static final float SELECTED_ITEM_WEIGHT = 1.8f;
    private static final float NORMAL_ITEM_WEIGHT = 1.0f;
    private static final int EDGE_ITEM_PADDING_DP = 14;

    private static final float GLASS_POSITION_OMEGA = 24f;
    private static final float GLASS_POSITION_ZETA = 0.86f;
    private static final float GLASS_WIDTH_OMEGA = 22f;
    private static final float GLASS_WIDTH_ZETA = 0.98f;
    private static final float GLASS_MAX_STRETCH = 0.16f;
    private static final float GLASS_MAX_SQUASH_Y = 0.05f;
    private static final float GLASS_MAX_ITEM_SCALE = 0.045f;
    private static final float GLASS_MAX_ITEM_LIFT_DP = 1.5f;
    private static final float GLASS_VELOCITY_REF_DP = 450f;
    private static final float GLASS_VERTICAL_DRAG_SLOP_DP = 48f;

    private LiquidGlassView liquidGlassView;
    private int touchSlop;

    private boolean hoverActive = false;
    private boolean touchActive = false;
    private boolean touchDragged = false;
    private boolean touchOutOfVerticalBounds = false;
    private boolean indicatorPreviewActive = false;
    private int touchDownPosition = -1;
    private float touchDownX;
    private float touchDownY;
    private float lastPointerContainerX;

    private boolean glassLoopRunning = false;
    private long lastFrameTimeNanos = 0L;

    private float glassCurrentCenterX;
    private float glassTargetCenterX;
    private float glassVelocityX;
    private float glassCurrentWidth;
    private float glassTargetWidth;
    private float glassWidthVelocity;
    private float glassHeight;
    private float glassCurrentAlpha = 0f;
    private float glassTargetAlpha = 0f;
    private float glassCurrentScale = 0.90f;
    private float glassTargetScale = 0.90f;

    private final Choreographer.FrameCallback glassFrameCallback =
            this::onGlassAnimationFrame;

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

        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        iconSize = dp(24);
        textSize = sp(12);
        barRadius = dp(32);
        indicatorRadius = dp(100);

        applyDefaultThemeColors(context);

        readAttributes(context, attrs);

        createNavigationView(context);

        updateBarBackground();

        if (menuResource != 0) {
            setMenu(menuResource);
        }
    }

    private boolean isDarkThemeActive(Context context) {
        if (themeMode == THEME_DARK) return true;
        if (themeMode == THEME_LIGHT) return false;
        int nightFlags = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * Applies the default monochrome Black & White palette for Light or Dark mode
     * without overriding any color explicitly customized by the caller.
     */
    private void applyDefaultThemeColors(Context context) {
        boolean dark = isDarkThemeActive(context);
        if (dark) {
            if (!hasCustomIconColor) iconColor = Color.parseColor("#8E8E93");
            if (!hasCustomSelectedIconColor) selectedIconColor = Color.WHITE;
            if (!hasCustomTextColor) textColor = Color.parseColor("#8E8E93");
            if (!hasCustomSelectedTextColor) selectedTextColor = Color.WHITE;
            if (!hasCustomBarColor) barColor = Color.parseColor("#0B0B0C");
            if (!hasCustomBarStrokeColor) barStrokeColor = Color.argb(46, 255, 255, 255);
            if (!hasCustomIndicatorColor) indicatorColor = Color.WHITE;
        } else {
            if (!hasCustomIconColor) iconColor = Color.parseColor("#757575");
            if (!hasCustomSelectedIconColor) selectedIconColor = Color.BLACK;
            if (!hasCustomTextColor) textColor = Color.parseColor("#757575");
            if (!hasCustomSelectedTextColor) selectedTextColor = Color.BLACK;
            if (!hasCustomBarColor) barColor = Color.WHITE;
            if (!hasCustomBarStrokeColor) barStrokeColor = Color.argb(32, 0, 0, 0);
            if (!hasCustomIndicatorColor) indicatorColor = Color.BLACK;
        }
    }

    private void readAttributes(Context context, AttributeSet attrs) {

        if (attrs == null) return;

        TypedArray a = context.obtainStyledAttributes(
                attrs,
                R.styleable.CustomBottomNavigation
        );

        themeMode = a.getInt(
                R.styleable.CustomBottomNavigation_cbnTheme,
                THEME_AUTO
        );
        applyDefaultThemeColors(context);

        menuResource = a.getResourceId(
                R.styleable.CustomBottomNavigation_cbnMenu, 0
        );

        iconSize = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnIconSize,
                dp(24)
        );

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnIconColor)) {
            hasCustomIconColor = true;
            iconColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnIconColor,
                    iconColor
            );
        }

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnSelectedIconColor)) {
            hasCustomSelectedIconColor = true;
            selectedIconColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnSelectedIconColor,
                    selectedIconColor
            );
        }

        textSize = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnTextSize,
                sp(12)
        );

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnTextColor)) {
            hasCustomTextColor = true;
            textColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnTextColor,
                    textColor
            );
        }

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnSelectedTextColor)) {
            hasCustomSelectedTextColor = true;
            selectedTextColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnSelectedTextColor,
                    selectedTextColor
            );
        }

        textVisibility = a.getInt(
                R.styleable.CustomBottomNavigation_cbnTextVisibility,
                1
        );

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnBarColor)) {
            hasCustomBarColor = true;
            barColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnBarColor,
                    barColor
            );
        }

        barRadius = a.getDimension(
                R.styleable.CustomBottomNavigation_cbnBarRadius,
                barRadius
        );

        barStrokeWidth = a.getDimensionPixelSize(
                R.styleable.CustomBottomNavigation_cbnBarStrokeWidth,
                0
        );

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnBarStrokeColor)) {
            hasCustomBarStrokeColor = true;
            barStrokeColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnBarStrokeColor,
                    barStrokeColor
            );
        }

        barBackground = a.getDrawable(
                R.styleable.CustomBottomNavigation_cbnBarBackground
        );

        if (a.hasValue(R.styleable.CustomBottomNavigation_cbnIndicatorColor)) {
            hasCustomIndicatorColor = true;
            indicatorColor = a.getColor(
                    R.styleable.CustomBottomNavigation_cbnIndicatorColor,
                    indicatorColor
            );
        }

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

        // Floating Liquid Glass capsule layered above the indicator and behind items.
        liquidGlassView = new LiquidGlassView(context);
        liquidGlassView.setClickable(false);
        liquidGlassView.setFocusable(false);
        liquidGlassView.setVisibility(View.INVISIBLE);
        container.addView(liquidGlassView, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT
        ));

        // Navigation items.
        itemsContainer = new LinearLayout(context);
        itemsContainer.setOrientation(LinearLayout.HORIZONTAL);
        itemsContainer.setGravity(Gravity.CENTER_VERTICAL);
        itemsContainer.setClipChildren(false);
        itemsContainer.setClipToPadding(false);
        // Keep the item layout full-width. The indicator uses these bounds directly.
        itemsContainer.setPadding(0, 0, 0, 0);
        itemsContainer.addOnLayoutChangeListener((v, left, top, right, bottom,
                                                  oldLeft, oldTop, oldRight, oldBottom) -> {
            if (hoverActive || touchActive) {
                updateGlassTargetFromPointer(lastPointerContainerX);
                ensureGlassLoopRunning();
            }
        });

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
        cancelGlassInteraction(true);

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

        // Keep the indicator aligned with the selected item when layout changes
        // outside an active selection or drag animation.
        item.addOnLayoutChangeListener((view, left, top, right, bottom,
                                        oldLeft, oldTop, oldRight, oldBottom) -> {
            if (position == selectedPosition && selectionAnimator == null
                    && !indicatorPreviewActive && indicatorInitialized) {
                updateIndicatorFromSelectedItem();
            }
        });

        itemIcons.add(icon);
        itemTitles.add(title);

        item.setOnClickListener(v -> {
            if (!isPositionEnabled(position)) return;
            if (selectedPosition == position) return;

            selectItem(position, true, true);
        });

        updateItemStyle(position, false);
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent event) {
        boolean handled = super.dispatchHoverEvent(event);

        if (!liquidGlassEffectEnabled || container == null
                || container.getWidth() <= 0 || itemViews.isEmpty()) {
            return handled;
        }

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_HOVER_ENTER
                || action == MotionEvent.ACTION_HOVER_MOVE) {
            float x = event.getX() - container.getLeft();
            float y = event.getY() - container.getTop();
            if (x >= 0f && x <= container.getWidth()
                    && y >= 0f && y <= container.getHeight()) {
                onHoverPointerMoved(x);
            } else {
                onHoverPointerExited();
            }
        } else if (action == MotionEvent.ACTION_HOVER_EXIT) {
            onHoverPointerExited();
        }

        return handled;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            handleTouchDown(ev);
        }

        boolean handled = super.dispatchTouchEvent(ev);

        if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                && touchActive) {
            endTapInteraction();
        }

        return handled;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (touchActive && ev.getActionMasked() == MotionEvent.ACTION_MOVE) {
            updateTouchDrag(ev);
            if (touchDragged) {
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return true;
            }
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!touchActive) {
            return super.onTouchEvent(ev);
        }

        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            updateTouchDrag(ev);
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            finishTouchDrag(ev, false);
            return true;
        } else if (action == MotionEvent.ACTION_CANCEL) {
            finishTouchDrag(ev, true);
            return true;
        }

        return super.onTouchEvent(ev);
    }

    private void onHoverPointerMoved(float containerX) {
        if (!liquidGlassEffectEnabled || container == null) return;

        float clampedX = clamp(containerX, 0f, container.getWidth());
        lastPointerContainerX = clampedX;
        int hoveredPos = findEnabledItemAtContainerX(clampedX);

        // Let an active selection animation finish if the cursor rests on the destination.
        if (selectionAnimator != null) {
            hoverActive = true;
            if (hoveredPos == selectedPosition || hoveredPos < 0) {
                return;
            }
            cancelSelectionAnimations();
        }

        boolean wasActive = hoverActive || touchActive;
        hoverActive = true;

        if (!wasActive && glassCurrentAlpha <= 0.01f) {
            seedGlassPositionFromSelectionOrFallback(clampedX, hoveredPos);
        }

        updateGlassTargetFromPointer(clampedX);
        refreshGlassTargets();
        ensureGlassLoopRunning();
    }

    private void onHoverPointerExited() {
        if (!hoverActive) return;
        hoverActive = false;
        if (selectionAnimator != null) return;
        refreshGlassTargets();
        ensureGlassLoopRunning();
    }

    private void handleTouchDown(MotionEvent ev) {
        if (container == null || container.getWidth() <= 0 || itemViews.isEmpty()) return;

        float x = ev.getX() - container.getLeft();
        float y = ev.getY() - container.getTop();
        if (x < 0f || x > container.getWidth() || y < 0f || y > container.getHeight()) {
            return;
        }

        int pos = findEnabledItemAtContainerX(x);
        if (pos < 0) return;

        touchActive = true;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        indicatorPreviewActive = false;
        touchDownPosition = pos;
        touchDownX = x;
        touchDownY = y;
        lastPointerContainerX = x;

        if (liquidGlassEffectEnabled && selectionAnimator == null) {
            if (!hoverActive && glassCurrentAlpha <= 0.01f) {
                seedGlassPositionFromSelectionOrFallback(x, pos);
            }
            updateGlassTargetFromPointer(x);
            refreshGlassTargets();
            ensureGlassLoopRunning();
        }
    }

    private void updateTouchDrag(MotionEvent ev) {
        if (!touchActive || container == null) return;

        float x = ev.getX() - container.getLeft();
        float y = ev.getY() - container.getTop();
        float clampedX = clamp(x, 0f, container.getWidth());
        float verticalSlop = dp(GLASS_VERTICAL_DRAG_SLOP_DP);
        boolean insideVertical = y >= -verticalSlop
                && y <= container.getHeight() + verticalSlop;

        touchOutOfVerticalBounds = !insideVertical;
        int currentTargetPos = insideVertical
                ? findEnabledItemAtContainerX(clampedX)
                : -1;

        if (!touchDragged) {
            float dist = (float) Math.hypot(x - touchDownX, y - touchDownY);
            if (dist > touchSlop
                    || (currentTargetPos >= 0 && currentTargetPos != touchDownPosition)) {
                touchDragged = true;
                activateIndicatorPreview();
                if (!liquidGlassEffectEnabled && glassCurrentAlpha <= 0.01f) {
                    seedGlassPositionFromSelectionOrFallback(clampedX,
                            currentTargetPos >= 0 ? currentTargetPos : touchDownPosition);
                }
            }
        }

        if (insideVertical) {
            lastPointerContainerX = clampedX;
            updateGlassTargetFromPointer(clampedX);
        } else if (selectedPosition >= 0 && selectedPosition < itemViews.size()) {
            IndicatorBounds selectedBounds =
                    getIndicatorBounds(itemViews.get(selectedPosition));
            if (selectedBounds != null) {
                glassTargetCenterX = selectedBounds.x + selectedBounds.width * 0.5f;
                glassTargetWidth = selectedBounds.width;
                glassHeight = selectedBounds.height;
            }
        }

        refreshGlassTargets();
        ensureGlassLoopRunning();
    }

    private void finishTouchDrag(MotionEvent ev, boolean cancelled) {
        if (!touchActive || container == null) return;

        float x = ev.getX() - container.getLeft();
        float y = ev.getY() - container.getTop();
        float clampedX = clamp(x, 0f, container.getWidth());
        float verticalSlop = dp(GLASS_VERTICAL_DRAG_SLOP_DP);
        boolean insideVertical = !cancelled
                && y >= -verticalSlop
                && y <= container.getHeight() + verticalSlop;

        boolean wasPreviewingIndicator = indicatorPreviewActive;
        int targetPos = insideVertical ? findEnabledItemAtContainerX(clampedX) : -1;

        touchActive = false;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        indicatorPreviewActive = false;
        touchDownPosition = -1;

        refreshGlassTargets();
        ensureGlassLoopRunning();

        if (targetPos >= 0 && targetPos != selectedPosition) {
            itemViews.get(targetPos).performClick();
        } else if (wasPreviewingIndicator && !liquidGlassEffectEnabled) {
            animateItemSelection(selectedPosition, selectedPosition, true);
        }
    }

    private void endTapInteraction() {
        touchActive = false;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        indicatorPreviewActive = false;
        touchDownPosition = -1;
        refreshGlassTargets();
        ensureGlassLoopRunning();
    }

    private void activateIndicatorPreview() {
        if (!indicatorInitialized || indicator == null
                || indicator.getVisibility() != View.VISIBLE) {
            return;
        }

        cancelSelectionAnimations();
        indicatorPreviewActive = true;
    }

    private void seedGlassPositionFromSelectionOrFallback(float containerX,
                                                          int fallbackPosition) {
        updateGlassTargetFromPointer(containerX);
        int seedPos = (selectedPosition >= 0 && selectedPosition < itemViews.size())
                ? selectedPosition
                : fallbackPosition;
        if (seedPos >= 0 && seedPos < itemViews.size()) {
            IndicatorBounds bounds = getIndicatorBounds(itemViews.get(seedPos));
            if (bounds != null) {
                glassCurrentCenterX = bounds.x + bounds.width * 0.5f;
                glassCurrentWidth = bounds.width;
                glassHeight = bounds.height;
                glassVelocityX = 0f;
                glassWidthVelocity = 0f;
                glassCurrentScale = 1.0f;
                return;
            }
        }
        glassCurrentCenterX = glassTargetCenterX;
        glassCurrentWidth = glassTargetWidth;
        glassVelocityX = 0f;
        glassWidthVelocity = 0f;
        glassCurrentScale = 1.0f;
    }

    /**
     * Maps a continuous pointer X position (in {@code container} coordinates) to a
     * smooth, magnetic-liquid target center and morphed pill width across enabled items.
     */
    private void updateGlassTargetFromPointer(float containerX) {
        List<IndicatorBounds> sortedBounds = getSortedEnabledIndicatorBounds();
        if (sortedBounds.isEmpty()) return;

        int count = sortedBounds.size();
        IndicatorBounds first = sortedBounds.get(0);
        IndicatorBounds last = sortedBounds.get(count - 1);

        glassHeight = first.height;

        float firstCenter = first.x + first.width * 0.5f;
        float lastCenter = last.x + last.width * 0.5f;
        float minX = firstCenter - first.width * 0.15f;
        float maxX = lastCenter + last.width * 0.15f;
        float x = clamp(containerX, minX, maxX);

        if (count == 1 || x <= firstCenter) {
            glassTargetCenterX = firstCenter + (x - firstCenter) * 0.28f;
            glassTargetWidth = first.width;
            return;
        }

        if (x >= lastCenter) {
            glassTargetCenterX = lastCenter + (x - lastCenter) * 0.28f;
            glassTargetWidth = last.width;
            return;
        }

        for (int i = 0; i < count - 1; i++) {
            IndicatorBounds left = sortedBounds.get(i);
            IndicatorBounds right = sortedBounds.get(i + 1);
            float leftCenter = left.x + left.width * 0.5f;
            float rightCenter = right.x + right.width * 0.5f;

            if (x <= rightCenter || i == count - 2) {
                float span = Math.max(1f, rightCenter - leftCenter);
                float t = clamp((x - leftCenter) / span, 0f, 1f);
                float smooth = t * t * (3f - 2f * t);
                // Blend linear pointer parallax with S-curve item attraction for fluid glide.
                float magnetic = 0.35f * t + 0.65f * smooth;

                glassTargetCenterX = leftCenter + span * magnetic;
                glassTargetWidth = left.width + (right.width - left.width) * smooth;
                return;
            }
        }
    }

    private List<IndicatorBounds> getSortedEnabledIndicatorBounds() {
        List<IndicatorBounds> result = new ArrayList<>(itemViews.size());
        for (int i = 0; i < itemViews.size(); i++) {
            if (!isPositionEnabled(i)) continue;
            IndicatorBounds bounds = getIndicatorBounds(itemViews.get(i));
            if (bounds != null) result.add(bounds);
        }

        // Insertion sort by physical X center so LTR and RTL behave identically.
        for (int i = 1; i < result.size(); i++) {
            IndicatorBounds key = result.get(i);
            float keyCenter = key.x + key.width * 0.5f;
            int j = i - 1;
            while (j >= 0) {
                IndicatorBounds cur = result.get(j);
                if (cur.x + cur.width * 0.5f <= keyCenter) break;
                result.set(j + 1, cur);
                j--;
            }
            result.set(j + 1, key);
        }
        return result;
    }

    private int findEnabledItemAtContainerX(float containerX) {
        int bestPos = -1;
        float bestDistance = Float.MAX_VALUE;
        for (int i = 0; i < itemViews.size(); i++) {
            if (!isPositionEnabled(i)) continue;
            View item = itemViews.get(i);
            if (item.getWidth() <= 0) continue;

            float left = itemsContainer.getLeft() + item.getLeft();
            float right = left + item.getWidth();
            if (containerX >= left && containerX < right) {
                return i;
            }

            float center = (left + right) * 0.5f;
            float dist = Math.abs(containerX - center);
            if (dist < bestDistance) {
                bestDistance = dist;
                bestPos = i;
            }
        }
        return bestPos;
    }

    private boolean isPositionEnabled(int position) {
        return position >= 0
                && position < menuItems.size()
                && menuItems.get(position).isEnabled();
    }

    private void refreshGlassTargets() {
        boolean showGlass = liquidGlassEffectEnabled
                && (hoverActive || (touchActive && !touchOutOfVerticalBounds));
        if (showGlass) {
            glassTargetAlpha = 1f;
            glassTargetScale = (touchActive && !touchOutOfVerticalBounds) ? 1.025f : 1.0f;
        } else {
            // When returning home, keep the capsule visible until it glides back to selection.
            glassTargetScale = 1.0f;
        }
    }

    private void ensureGlassLoopRunning() {
        if (glassLoopRunning || !isAttachedToWindow()) return;
        glassLoopRunning = true;
        lastFrameTimeNanos = 0L;
        Choreographer.getInstance().postFrameCallback(glassFrameCallback);
    }

    private void stopGlassLoop() {
        if (!glassLoopRunning) return;
        glassLoopRunning = false;
        lastFrameTimeNanos = 0L;
        Choreographer.getInstance().removeFrameCallback(glassFrameCallback);
    }

    private void onGlassAnimationFrame(long frameTimeNanos) {
        if (!glassLoopRunning) return;

        float dt = lastFrameTimeNanos == 0L
                ? (1f / 60f)
                : (frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f;
        lastFrameTimeNanos = frameTimeNanos;
        dt = clamp(dt, 0.001f, 0.032f);

        boolean activeInteraction = hoverActive || (touchActive && !touchOutOfVerticalBounds);
        if (activeInteraction) {
            updateGlassTargetFromPointer(lastPointerContainerX);
            glassTargetAlpha = liquidGlassEffectEnabled ? 1f : 0f;
        } else {
            if (selectedPosition >= 0 && selectedPosition < itemViews.size()) {
                IndicatorBounds selectedBounds =
                        getIndicatorBounds(itemViews.get(selectedPosition));
                if (selectedBounds != null) {
                    glassTargetCenterX = selectedBounds.x + selectedBounds.width * 0.5f;
                    glassTargetWidth = selectedBounds.width;
                    glassHeight = selectedBounds.height;
                }
            }
            float distHome = Math.abs(glassTargetCenterX - glassCurrentCenterX);
            float speedHome = Math.abs(glassVelocityX);
            if (!liquidGlassEffectEnabled
                    || (distHome < dp(3) && speedHome < dp(45))) {
                glassTargetAlpha = 0f;
            } else {
                glassTargetAlpha = 1f;
            }
        }

        // Substep spring integration for rock-solid stability across 60Hz-120Hz.
        float subDt = dt * 0.5f;
        for (int step = 0; step < 2; step++) {
            float accelX = GLASS_POSITION_OMEGA * GLASS_POSITION_OMEGA
                    * (glassTargetCenterX - glassCurrentCenterX)
                    - 2f * GLASS_POSITION_ZETA * GLASS_POSITION_OMEGA * glassVelocityX;
            glassVelocityX += accelX * subDt;
            glassCurrentCenterX += glassVelocityX * subDt;

            float accelW = GLASS_WIDTH_OMEGA * GLASS_WIDTH_OMEGA
                    * (glassTargetWidth - glassCurrentWidth)
                    - 2f * GLASS_WIDTH_ZETA * GLASS_WIDTH_OMEGA * glassWidthVelocity;
            glassWidthVelocity += accelW * subDt;
            glassCurrentWidth += glassWidthVelocity * subDt;
        }

        float alphaRate = glassTargetAlpha > glassCurrentAlpha ? 20f : 14f;
        float alphaStep = 1f - (float) Math.exp(-alphaRate * dt);
        glassCurrentAlpha += (glassTargetAlpha - glassCurrentAlpha) * alphaStep;

        float scaleStep = 1f - (float) Math.exp(-16f * dt);
        glassCurrentScale += (glassTargetScale - glassCurrentScale) * scaleStep;

        renderGlassAndIndicatorFrame();

        if (!activeInteraction && glassCurrentAlpha < 0.005f
                && Math.abs(glassTargetCenterX - glassCurrentCenterX) < dp(2)) {
            finishGlassLoopHidden();
            return;
        }

        boolean glassSettled = Math.abs(glassTargetCenterX - glassCurrentCenterX) < 0.25f
                && Math.abs(glassVelocityX) < 2f
                && Math.abs(glassTargetWidth - glassCurrentWidth) < 0.25f
                && Math.abs(glassWidthVelocity) < 2f
                && Math.abs(glassTargetAlpha - glassCurrentAlpha) < 0.005f
                && Math.abs(glassTargetScale - glassCurrentScale) < 0.002f;

        if (activeInteraction && glassSettled) {
            glassCurrentCenterX = glassTargetCenterX;
            glassCurrentWidth = glassTargetWidth;
            glassVelocityX = 0f;
            glassWidthVelocity = 0f;
            glassCurrentAlpha = glassTargetAlpha;
            glassCurrentScale = glassTargetScale;
            renderGlassAndIndicatorFrame();
            stopGlassLoop();
            return;
        }

        Choreographer.getInstance().postFrameCallback(glassFrameCallback);
    }

    private void renderGlassAndIndicatorFrame() {
        float speedRef = Math.max(dp(GLASS_VELOCITY_REF_DP), 1f);
        float signedVel = clamp(glassVelocityX / speedRef, -1f, 1f);
        float speedNorm = Math.abs(signedVel);

        float pillWidth = Math.max(1f,
                glassCurrentWidth * (1f + GLASS_MAX_STRETCH * speedNorm) * glassCurrentScale);
        float pillHeight = Math.max(1f,
                glassHeight * (1f - GLASS_MAX_SQUASH_Y * speedNorm) * glassCurrentScale);
        float pillX = glassCurrentCenterX - pillWidth * 0.5f;
        float pillY = indicatorMarginTop + (glassHeight - pillHeight) * 0.5f;

        if (liquidGlassEffectEnabled && liquidGlassView != null && glassHeight > 0f) {
            liquidGlassView.setVisibility(
                    glassCurrentAlpha > 0.005f ? View.VISIBLE : View.INVISIBLE
            );
            liquidGlassView.updatePill(
                    pillX,
                    pillY,
                    pillWidth,
                    pillHeight,
                    indicatorRadius,
                    glassCurrentAlpha,
                    signedVel,
                    false
            );
            updateItemProximityLift(glassCurrentCenterX, glassCurrentAlpha, -1);

            // Never leave a second stationary indicator behind on the selected tab:
            // move and cross-fade the indicator together with the single floating capsule.
            if (indicator != null && indicatorInitialized) {
                setIndicatorBounds(pillX, Math.round(pillWidth), Math.round(pillHeight));
                float dimFactor = indicatorBackground != null ? 0.45f : 1.0f;
                indicator.setAlpha(indicatorAlpha * Math.max(0f, 1f - dimFactor * glassCurrentAlpha));
            }
        } else {
            if (liquidGlassView != null) {
                liquidGlassView.setVisibility(View.INVISIBLE);
            }
            if (indicatorPreviewActive && glassHeight > 0f) {
                setIndicatorBounds(pillX, Math.round(pillWidth), Math.round(glassHeight));
                indicator.setAlpha(indicatorAlpha);
            }
        }
    }

    private void updateItemProximityLift(float capsuleCenterX,
                                         float strength,
                                         int excludePosition) {
        for (int i = 0; i < itemViews.size(); i++) {
            View item = itemViews.get(i);
            if (i == excludePosition) continue;
            if (!liquidGlassEffectEnabled || strength <= 0.005f || !isPositionEnabled(i)
                    || item.getWidth() <= 0) {
                if (item.getScaleX() != 1f) item.setScaleX(1f);
                if (item.getScaleY() != 1f) item.setScaleY(1f);
                if (item.getTranslationY() != 0f) item.setTranslationY(0f);
                continue;
            }

            float itemCenter = itemsContainer.getLeft() + item.getLeft()
                    + item.getWidth() * 0.5f;
            float radius = Math.max(item.getWidth() * 0.78f, dp(48));
            float dist = Math.abs(capsuleCenterX - itemCenter);
            float raw = Math.max(0f, 1f - dist / radius);
            float smooth = raw * raw * (3f - 2f * raw);
            float lift = smooth * strength;

            float scale = 1f + GLASS_MAX_ITEM_SCALE * lift;
            float ty = -dp(GLASS_MAX_ITEM_LIFT_DP) * lift;
            item.setScaleX(scale);
            item.setScaleY(scale);
            item.setTranslationY(ty);
        }
    }

    private void finishGlassLoopHidden() {
        stopGlassLoop();
        glassCurrentAlpha = 0f;
        glassTargetAlpha = 0f;
        glassVelocityX = 0f;
        glassWidthVelocity = 0f;
        glassCurrentScale = 1.0f;
        if (liquidGlassView != null) {
            liquidGlassView.clearPill();
            liquidGlassView.setVisibility(View.INVISIBLE);
        }
        if (indicator != null) {
            indicator.setAlpha(indicatorAlpha);
            updateIndicatorFromSelectedItem();
        }
        resetItemTransforms();
    }

    private void cancelGlassInteraction(boolean restoreIndicator) {
        stopGlassLoop();
        hoverActive = false;
        touchActive = false;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        boolean wasPreviewing = indicatorPreviewActive;
        indicatorPreviewActive = false;
        touchDownPosition = -1;
        glassCurrentAlpha = 0f;
        glassTargetAlpha = 0f;
        glassVelocityX = 0f;
        glassWidthVelocity = 0f;
        glassCurrentScale = 1.0f;
        if (liquidGlassView != null) {
            liquidGlassView.clearPill();
            liquidGlassView.setVisibility(View.INVISIBLE);
        }
        if (indicator != null) {
            indicator.setAlpha(indicatorAlpha);
        }
        resetItemTransforms();
        if (restoreIndicator && (wasPreviewing || indicatorInitialized)) {
            updateIndicatorFromSelectedItem();
        }
    }

    private void resetItemTransforms() {
        for (int i = 0; i < itemViews.size(); i++) {
            View item = itemViews.get(i);
            item.animate().cancel();
            item.setPressed(false);
            item.setScaleX(1f);
            item.setScaleY(1f);
            item.setTranslationY(0f);
            item.setTranslationZ(0f);
            if (i < itemIcons.size()) {
                ImageView icon = itemIcons.get(i);
                icon.setScaleX(1f);
                icon.setScaleY(1f);
            }
            if (i < itemTitles.size()) {
                TextView title = itemTitles.get(i);
                title.setAlpha(1f);
                title.setTranslationY(0f);
            }
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    // ---------------------------------------------------------
    // SELECTION
    // ---------------------------------------------------------

    private void selectItem(int position,
                            boolean animate,
                            boolean notifyListener) {

        if (position < 0 || position >= itemViews.size()) return;

        int previousPosition = selectedPosition;

        // Stop any active selection transition before changing selection so the
        // current visual weights and indicator bounds serve as the new start state.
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

        animateItemSelection(position, previousPosition, animate);

        if (notifyListener && listener != null) {
            listener.onItemSelected(selectedItemId);
        }
    }

    private void updateItemStyle(int position, boolean selected) {

        View itemView = itemViews.get(position);
        boolean enabled = isPositionEnabled(position);
        itemView.setEnabled(enabled);
        itemView.setClickable(enabled);
        itemView.setFocusable(enabled);
        itemView.setAlpha(enabled ? 1f : 0.45f);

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
        icon.setScaleX(1f);
        icon.setScaleY(1f);

        title.setTextColor(
                selected ? selectedTextColor : textColor
        );
        title.setAlpha(1f);
        title.setTranslationY(0f);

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
     * Runs a unified choreographed selection animation: the indicator glides ahead
     * with subtle liquid stretch while item weights expand, colors cross-fade,
     * the active icon pops gently, and the selected label fades in smoothly.
     */
    private void animateItemSelection(int position, int previousPosition, boolean animate) {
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

        View target = itemViews.get(position);
        if (!animate || !animationEnabled || !indicatorInitialized
                || !target.isLaidOut() || !itemsContainer.isLaidOut()
                || container.getHeight() <= 0) {
            applyItemWeights(endWeights);
            itemsContainer.requestLayout();
            itemsContainer.post(this::updateIndicatorFromSelectedItem);
            return;
        }

        final int boundsHeight = container.getHeight()
                - indicatorMarginTop - indicatorMarginBottom;
        if (boundsHeight <= 0) {
            applyItemWeights(endWeights);
            return;
        }

        IndicatorBounds endBounds = computeBoundsFromWeights(position, endWeights, boundsHeight);
        if (endBounds == null) {
            applyItemWeights(endWeights);
            itemsContainer.post(this::updateIndicatorFromSelectedItem);
            return;
        }

        final float startGlassAlpha = glassCurrentAlpha;
        final boolean handoffFromGlass = startGlassAlpha > 0.05f;
        final float fromCenter = handoffFromGlass
                ? glassCurrentCenterX
                : indicator.getTranslationX()
                + (((FrameLayout.LayoutParams) indicator.getLayoutParams()).width > 0
                ? ((FrameLayout.LayoutParams) indicator.getLayoutParams()).width * 0.5f
                : endBounds.width * 0.5f);
        final float fromWidth = handoffFromGlass && glassCurrentWidth > 0f
                ? glassCurrentWidth
                : (((FrameLayout.LayoutParams) indicator.getLayoutParams()).width > 0
                ? ((FrameLayout.LayoutParams) indicator.getLayoutParams()).width
                : endBounds.width);

        // Hand off seamlessly from any active hover/drag loop into the selection spring.
        stopGlassLoop();
        touchActive = false;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        indicatorPreviewActive = false;
        touchDownPosition = -1;

        final float finalToCenter = endBounds.x + endBounds.width * 0.5f;
        final float travelDistance = Math.abs(finalToCenter - fromCenter);
        final float travelDir = finalToCenter >= fromCenter ? 1f : -1f;
        final boolean hasPrevious = previousPosition >= 0
                && previousPosition < count
                && previousPosition != position;

        if (textVisibility == 1) {
            TextView activeTitle = itemTitles.get(position);
            activeTitle.setAlpha(0f);
            activeTitle.setTranslationY(dp(4f));
        }

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        selectionAnimator = animator;
        animator.setDuration(SELECTION_ANIMATION_DURATION);
        animator.setInterpolator(new LinearInterpolator());

        animator.addUpdateListener(valueAnimator -> {
            if (selectionAnimator != animator) return;

            float fraction = (float) valueAnimator.getAnimatedValue();
            float weightT = liquidSpring(fraction, 0.78f, 9.5f);
            float indLinear = clamp(fraction / 0.94f, 0f, 1f);
            float indT = liquidSpring(indLinear, 0.68f, 10.5f);
            float indSlope = liquidSpringSlope(indLinear, 0.68f, 10.5f);
            float velNorm = clamp(Math.abs(indSlope) / 3.2f, 0f, 1f);
            float signedVel = clamp(travelDir * indSlope / 3.2f, -1f, 1f);

            float[] currentWeights = new float[count];
            for (int i = 0; i < count; i++) {
                currentWeights[i] = Math.max(0.5f, startWeights[i]
                        + (endWeights[i] - startWeights[i]) * weightT);
            }
            applyItemWeights(currentWeights);

            IndicatorBounds liveTarget =
                    computeBoundsFromWeights(position, currentWeights, boundsHeight);
            if (liveTarget != null) {
                float toCenter = liveTarget.x + liveTarget.width * 0.5f;
                float toWidth = liveTarget.width;

                float center = fromCenter + (toCenter - fromCenter) * indT;
                float baseWidth = fromWidth + (toWidth - fromWidth) * indT;
                float stretch = Math.min(baseWidth * INDICATOR_STRETCH_FACTOR,
                        travelDistance * 0.14f) * velNorm;

                int pillW = Math.max(1, Math.round(baseWidth + stretch));
                float pillH = Math.max(1f, boundsHeight * (1f - 0.06f * velNorm));
                float pillX = center - pillW * 0.5f;
                float pillY = indicatorMarginTop + (boundsHeight - pillH) * 0.5f;

                setIndicatorBounds(pillX, pillW, Math.round(pillH));

                if (liquidGlassEffectEnabled && liquidGlassView != null) {
                    float sheenAlpha = handoffFromGlass
                            ? startGlassAlpha * (1f - easeInOutCubic(
                            clamp((fraction - 0.10f) / 0.90f, 0f, 1f)))
                            : 0.92f * (float) Math.sin(
                            Math.PI * clamp(fraction / 0.92f, 0f, 1f));

                    glassCurrentCenterX = center;
                    glassCurrentWidth = pillW;
                    glassHeight = boundsHeight;
                    glassCurrentAlpha = sheenAlpha;

                    liquidGlassView.setVisibility(
                            sheenAlpha > 0.005f ? View.VISIBLE : View.INVISIBLE
                    );
                    liquidGlassView.updatePill(
                            pillX,
                            pillY,
                            pillW,
                            pillH,
                            indicatorRadius,
                            sheenAlpha,
                            signedVel,
                            false
                    );

                    float dimFactor = indicatorBackground != null ? 0.45f : 1.0f;
                    indicator.setAlpha(
                            indicatorAlpha * Math.max(0f, 1f - dimFactor * sheenAlpha)
                    );
                    updateItemProximityLift(center, sheenAlpha * 0.85f, position);
                } else {
                    indicator.setAlpha(indicatorAlpha);
                }
            }

            // Smoothly rise and fade the newly selected title in as the tab expands.
            if (textVisibility == 1) {
                float titleReveal = clamp((weightT - 0.12f) / 0.70f, 0f, 1f);
                TextView activeTitle = itemTitles.get(position);
                activeTitle.setAlpha(titleReveal);
                activeTitle.setTranslationY(dp(4f) * (1f - titleReveal));
            }

            // Cross-fade icon/text colors and apply a liquid spring pop to the selected icon.
            float colorT = clamp(indT, 0f, 1f);
            int activeIconTint = lerpColor(iconColor, selectedIconColor, colorT);
            int activeTextTint = lerpColor(textColor, selectedTextColor, colorT);
            itemIcons.get(position).setImageTintList(ColorStateList.valueOf(activeIconTint));
            itemTitles.get(position).setTextColor(activeTextTint);

            float popPhase = clamp(fraction / 0.58f, 0f, 1f);
            float iconPop = 1f + 0.13f * (float) Math.sin(Math.PI * popPhase)
                    * (float) Math.exp(-1.5f * fraction);
            itemIcons.get(position).setScaleX(iconPop);
            itemIcons.get(position).setScaleY(iconPop);

            if (hasPrevious) {
                int prevIconTint = lerpColor(selectedIconColor, iconColor, colorT);
                int prevTextTint = lerpColor(selectedTextColor, textColor, colorT);
                itemIcons.get(previousPosition)
                        .setImageTintList(ColorStateList.valueOf(prevIconTint));
                itemTitles.get(previousPosition).setTextColor(prevTextTint);
            }
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (selectionAnimator != animator) return;
                selectionAnimator = null;
                glassCurrentAlpha = 0f;
                if (liquidGlassView != null) {
                    liquidGlassView.clearPill();
                    liquidGlassView.setVisibility(View.INVISIBLE);
                }
                if (indicator != null) {
                    indicator.setAlpha(indicatorAlpha);
                }
                resetItemTransforms();
                applyItemWeights(endWeights);
                for (int i = 0; i < count; i++) {
                    updateItemStyle(i, i == selectedPosition);
                }
                itemsContainer.post(ShivamBottomNavigation.this::updateIndicatorFromSelectedItem);
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                if (selectionAnimator == animator) {
                    selectionAnimator = null;
                    glassCurrentAlpha = 0f;
                    if (liquidGlassView != null) {
                        liquidGlassView.clearPill();
                        liquidGlassView.setVisibility(View.INVISIBLE);
                    }
                    if (indicator != null) {
                        indicator.setAlpha(indicatorAlpha);
                    }
                    resetItemTransforms();
                    for (int i = 0; i < count; i++) {
                        updateItemStyle(i, i == selectedPosition);
                    }
                }
            }
        });
        animator.start();
    }

    private static float liquidSpring(float t, float zeta, float omega) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        float raw = liquidSpringRaw(t, zeta, omega);
        float end = liquidSpringRaw(1f, zeta, omega);
        return end != 0f ? raw / end : t;
    }

    private static float liquidSpringRaw(float t, float zeta, float omega) {
        double wd = omega * Math.sqrt(Math.max(0.01, 1.0 - zeta * zeta));
        double decay = Math.exp(-zeta * omega * t);
        double coeff = zeta / Math.sqrt(Math.max(0.01, 1.0 - zeta * zeta));
        return (float) (1.0 - decay * (Math.cos(wd * t) + coeff * Math.sin(wd * t)));
    }

    private static float liquidSpringSlope(float t, float zeta, float omega) {
        float t0 = clamp(t - 0.01f, 0f, 1f);
        float t1 = clamp(t + 0.01f, 0f, 1f);
        float dt = t1 - t0;
        if (dt <= 0.0001f) return 0f;
        return (liquidSpring(t1, zeta, omega) - liquidSpring(t0, zeta, omega)) / dt;
    }

    private IndicatorBounds computeBoundsFromWeights(int targetPos,
                                                     float[] weights,
                                                     int height) {
        int containerWidth = itemsContainer.getWidth();
        if (containerWidth <= 0 || targetPos < 0 || targetPos >= weights.length) {
            return null;
        }

        float totalWeight = 0f;
        for (float w : weights) {
            totalWeight += w;
        }
        if (totalWeight <= 0f) return null;

        boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        float weightBefore = 0f;
        if (rtl) {
            for (int i = targetPos + 1; i < weights.length; i++) {
                weightBefore += weights[i];
            }
        } else {
            for (int i = 0; i < targetPos; i++) {
                weightBefore += weights[i];
            }
        }

        float itemLeft = itemsContainer.getLeft()
                + containerWidth * (weightBefore / totalWeight);
        float itemWidth = containerWidth * (weights[targetPos] / totalWeight);

        int leftMargin = rtl ? indicatorMarginEnd : indicatorMarginStart;
        int rightMargin = rtl ? indicatorMarginStart : indicatorMarginEnd;

        int width = Math.round(itemWidth - leftMargin - rightMargin);
        if (width <= 0 || height <= 0) return null;

        return new IndicatorBounds(itemLeft + leftMargin, width, height);
    }

    private static float easeInOutCubic(float t) {
        return t < 0.5f
                ? 4f * t * t * t
                : 1f - (float) Math.pow(-2f * t + 2f, 3) * 0.5f;
    }

    private static int lerpColor(int fromColor, int toColor, float t) {
        int a = Math.round(Color.alpha(fromColor) + (Color.alpha(toColor) - Color.alpha(fromColor)) * t);
        int r = Math.round(Color.red(fromColor) + (Color.red(toColor) - Color.red(fromColor)) * t);
        int g = Math.round(Color.green(fromColor) + (Color.green(toColor) - Color.green(fromColor)) * t);
        int b = Math.round(Color.blue(fromColor) + (Color.blue(toColor) - Color.blue(fromColor)) * t);
        return Color.argb(a, r, g, b);
    }

    private void cancelSelectionAnimations() {
        ValueAnimator anim = selectionAnimator;
        selectionAnimator = null;
        if (anim != null) anim.cancel();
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
        if (selectionAnimator != null) return;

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

            if (barStrokeWidth > 0 && drawable instanceof GradientDrawable) {
                ((GradientDrawable) drawable).setStroke(barStrokeWidth, barStrokeColor);
            }

            setBackground(drawable);

        } else {

            GradientDrawable drawable = new GradientDrawable();

            drawable.setColor(barColor);
            drawable.setCornerRadius(barRadius);
            if (barStrokeWidth > 0) {
                drawable.setStroke(barStrokeWidth, barStrokeColor);
            }

            setBackground(drawable);
        }

        setClipToOutline(true);
        updateLiquidGlassStyle();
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
        updateLiquidGlassStyle();
    }

    private void updateLiquidGlassStyle() {
        if (liquidGlassView == null) return;
        liquidGlassView.setStyle(isBarSurfaceLight(), indicatorColor);
    }

    private boolean isBarSurfaceLight() {
        if (barBackground instanceof ColorDrawable) {
            int bgColor = ((ColorDrawable) barBackground).getColor();
            if (Color.alpha(bgColor) >= 128) {
                return isColorLight(bgColor);
            }
        }
        return isColorLight(barColor);
    }

    private static boolean isColorLight(int color) {
        double luminance = (0.299 * Color.red(color)
                + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color)) / 255.0;
        return luminance >= 0.55;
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

    /** Returns whether selection slide and expansion animations are enabled. */
    public boolean isAnimationEnabled() {
        return animationEnabled;
    }

    /** Enables or disables the Liquid Glass-style hover and touch feedback. */
    public void setLiquidGlassEffectEnabled(boolean enabled) {
        liquidGlassEffectEnabled = enabled;
        if (!enabled) {
            hoverActive = false;
            glassCurrentAlpha = 0f;
            glassTargetAlpha = 0f;
            if (liquidGlassView != null) {
                liquidGlassView.clearPill();
                liquidGlassView.setVisibility(View.INVISIBLE);
            }
            resetItemTransforms();
            if (!indicatorPreviewActive) {
                stopGlassLoop();
            }
        }
    }

    /** Returns whether the Liquid Glass hover and drag interaction is enabled. */
    public boolean isLiquidGlassEffectEnabled() {
        return liquidGlassEffectEnabled;
    }

    /** Sets the indicator opacity in the range {@code [0.0, 1.0]}. */
    public void setIndicatorAlpha(float alpha) {
        indicatorAlpha = clamp(alpha, 0f, 1f);
        if (indicator != null) {
            indicator.setAlpha(indicatorAlpha);
        }
    }

    /** Sets the navigation bar corner radius in dp. */
    public void setBarRadius(float radiusDp) {
        barRadius = dp(radiusDp);
        if (barBackground == null) {
            updateBarBackground();
        }
    }

    /** Sets the navigation bar outline stroke width in dp. */
    public void setBarStrokeWidth(float widthDp) {
        barStrokeWidth = Math.max(0, dp(widthDp));
        updateBarBackground();
    }

    /** Returns the navigation bar outline stroke width in pixels. */
    public int getBarStrokeWidth() {
        return barStrokeWidth;
    }

    /** Sets the navigation bar outline stroke color. */
    public void setBarStrokeColor(int color) {
        hasCustomBarStrokeColor = true;
        barStrokeColor = color;
        updateBarBackground();
    }

    /** Returns the navigation bar outline stroke color. */
    public int getBarStrokeColor() {
        return barStrokeColor;
    }

    /** Sets both the navigation bar stroke width (in dp) and stroke color. */
    public void setBarStroke(float widthDp, int color) {
        barStrokeWidth = Math.max(0, dp(widthDp));
        hasCustomBarStrokeColor = true;
        barStrokeColor = color;
        updateBarBackground();
    }

    /** Sets the indicator corner radius in dp. */
    public void setIndicatorRadius(float radiusDp) {
        indicatorRadius = dp(radiusDp);
        if (indicatorBackground == null) {
            updateIndicatorBackground();
        }
        if (liquidGlassView != null) {
            liquidGlassView.invalidate();
        }
    }

    /** Sets the indicator margins in dp. */
    public void setIndicatorMargins(int startDp, int topDp, int endDp, int bottomDp) {
        indicatorMarginStart = dp(startDp);
        indicatorMarginTop = dp(topDp);
        indicatorMarginEnd = dp(endDp);
        indicatorMarginBottom = dp(bottomDp);
        updateIndicatorFromSelectedItem();
    }

    /** Sets the navigation item label text size in sp. */
    public void setTextSize(float sizeSp) {
        textSize = sp(sizeSp);
        for (TextView title : itemTitles) {
            title.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
        }
        requestLayout();
    }

    /** Enables or disables a menu item by its ID at runtime. */
    public void setItemEnabled(int itemId, boolean enabled) {
        for (int i = 0; i < menuItems.size(); i++) {
            MenuItem menuItem = menuItems.get(i);
            if (menuItem.getItemId() == itemId) {
                menuItem.setEnabled(enabled);
                updateItemStyle(i, i == selectedPosition);
                return;
            }
        }
    }

    /** Returns whether the menu item with {@code itemId} is enabled. */
    public boolean isItemEnabled(int itemId) {
        for (MenuItem menuItem : menuItems) {
            if (menuItem.getItemId() == itemId) {
                return menuItem.isEnabled();
            }
        }
        return false;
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

    /**
     * Sets the default Black &amp; White theme mode ({@link #THEME_AUTO},
     * {@link #THEME_LIGHT}, or {@link #THEME_DARK}) and refreshes uncustomized colors.
     */
    public void setThemeMode(int mode) {
        themeMode = mode;
        applyDefaultThemeColors(getContext());
        if (barBackground == null) {
            updateBarBackground();
        }
        if (indicatorBackground == null) {
            updateIndicatorBackground();
        }
        for (int i = 0; i < itemViews.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    /** Returns the active Black &amp; White theme mode. */
    public int getThemeMode() {
        return themeMode;
    }

    public void setBarColor(int color) {

        hasCustomBarColor = true;
        barColor = color;
        barBackground = null;

        updateBarBackground();
    }

    public void setIndicatorColor(int color) {

        hasCustomIndicatorColor = true;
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

        hasCustomTextColor = true;
        textColor = color;

        for (int i = 0; i < itemTitles.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setSelectedTextColor(int color) {

        hasCustomSelectedTextColor = true;
        selectedTextColor = color;

        for (int i = 0; i < itemTitles.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setIconColor(int color) {

        hasCustomIconColor = true;
        iconColor = color;

        for (int i = 0; i < itemIcons.size(); i++) {
            updateItemStyle(i, i == selectedPosition);
        }
    }

    public void setSelectedIconColor(int color) {

        hasCustomSelectedIconColor = true;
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
            cancelGlassInteraction(false);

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

    @Override
    protected void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (themeMode == THEME_AUTO) {
            applyDefaultThemeColors(getContext());
            if (barBackground == null) updateBarBackground();
            if (indicatorBackground == null) updateIndicatorBackground();
            for (int i = 0; i < itemViews.size(); i++) {
                updateItemStyle(i, i == selectedPosition);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelSelectionAnimations();
        cancelGlassInteraction(false);
    }

    /**
     * Renders the floating Liquid Glass capsule with adaptive light/dark frosted fill,
     * specular rim highlight, and a velocity-reactive sheen with zero allocations per frame.
     */
    private static final class LiquidGlassView extends View {

        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint specularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF pillRect = new RectF();
        private final RectF shadowRect = new RectF();
        private final RectF borderRect = new RectF();
        private final RectF innerRect = new RectF();

        private final Matrix verticalMatrix = new Matrix();
        private final Matrix specularMatrix = new Matrix();

        private final float strokeWidth;
        private final float shadowExpand;
        private final float shadowOffsetY;

        private LinearGradient bodyGradient;
        private LinearGradient borderGradient;
        private LinearGradient innerRimGradient;
        private RadialGradient specularGradient;

        private boolean shadersInitialized = false;
        private boolean lightSurface = false;
        private int accentColor = Color.WHITE;

        private boolean hasPill = false;
        private boolean hoverOnly = false;
        private float pillX;
        private float pillY;
        private float pillWidth;
        private float pillHeight;
        private float pillCornerRadius;
        private float velocityNorm;

        LiquidGlassView(Context context) {
            super(context);
            setWillNotDraw(false);
            strokeWidth = dpF(1f);
            shadowExpand = dpF(1.5f);
            shadowOffsetY = dpF(2f);

            shadowPaint.setStyle(Paint.Style.FILL);
            fillPaint.setStyle(Paint.Style.FILL);
            specularPaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(strokeWidth);
            innerRimPaint.setStyle(Paint.Style.STROKE);
            innerRimPaint.setStrokeWidth(strokeWidth * 0.85f);
        }

        void setStyle(boolean lightSurface, int accentColor) {
            if (shadersInitialized
                    && this.lightSurface == lightSurface
                    && this.accentColor == accentColor) {
                return;
            }
            this.lightSurface = lightSurface;
            this.accentColor = accentColor;
            this.shadersInitialized = true;

            int tintR = Color.red(accentColor);
            int tintG = Color.green(accentColor);
            int tintB = Color.blue(accentColor);

            if (lightSurface) {
                shadowPaint.setColor(Color.argb(26, 15, 23, 42));

                int topBody = Color.argb(175, 255, 255, 255);
                int midBody = Color.argb(48, tintR, tintG, tintB);
                int bottomBody = Color.argb(30, tintR, tintG, tintB);
                bodyGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] { topBody, midBody, bottomBody },
                        new float[] { 0f, 0.55f, 1f },
                        Shader.TileMode.CLAMP
                );

                borderGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(26, 15, 23, 42),
                                Color.argb(42, 15, 23, 42)
                        },
                        new float[] { 0f, 1f },
                        Shader.TileMode.CLAMP
                );

                innerRimGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(210, 255, 255, 255),
                                Color.argb(64, 255, 255, 255)
                        },
                        new float[] { 0f, 1f },
                        Shader.TileMode.CLAMP
                );

                specularGradient = new RadialGradient(
                        0f, 0f, 1f,
                        new int[] {
                                Color.argb(145, 255, 255, 255),
                                Color.argb(56, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.55f, 1f },
                        Shader.TileMode.CLAMP
                );
            } else {
                shadowPaint.setColor(Color.argb(54, 0, 0, 0));

                int topBody = Color.argb(66, 255, 255, 255);
                int midBody = Color.argb(46,
                        (255 * 2 + tintR) / 3,
                        (255 * 2 + tintG) / 3,
                        (255 * 2 + tintB) / 3);
                int bottomBody = Color.argb(26, 255, 255, 255);
                bodyGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] { topBody, midBody, bottomBody },
                        new float[] { 0f, 0.52f, 1f },
                        Shader.TileMode.CLAMP
                );

                borderGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(140, 255, 255, 255),
                                Color.argb(46, 255, 255, 255),
                                Color.argb(88, 255, 255, 255)
                        },
                        new float[] { 0f, 0.5f, 1f },
                        Shader.TileMode.CLAMP
                );

                innerRimGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(72, 255, 255, 255),
                                Color.argb(0, 255, 255, 255)
                        },
                        new float[] { 0f, 1f },
                        Shader.TileMode.CLAMP
                );

                specularGradient = new RadialGradient(
                        0f, 0f, 1f,
                        new int[] {
                                Color.argb(76, 255, 255, 255),
                                Color.argb(26, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.55f, 1f },
                        Shader.TileMode.CLAMP
                );
            }

            fillPaint.setShader(bodyGradient);
            borderPaint.setShader(borderGradient);
            innerRimPaint.setShader(innerRimGradient);
            specularPaint.setShader(specularGradient);
            invalidate();
        }

        void updatePill(float x, float y, float width, float height,
                        float cornerRadius, float alpha,
                        float velocityNorm, boolean hoverOnly) {
            this.hasPill = true;
            this.hoverOnly = hoverOnly;
            this.pillX = x;
            this.pillY = y;
            this.pillWidth = width;
            this.pillHeight = height;
            this.pillCornerRadius = cornerRadius;
            this.velocityNorm = velocityNorm;
            setAlpha(alpha);
            invalidate();
        }

        void clearPill() {
            this.hasPill = false;
            this.hoverOnly = false;
            setAlpha(0f);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!hasPill || pillWidth <= 1f || pillHeight <= 1f || !shadersInitialized) {
                return;
            }

            float radius = Math.min(pillCornerRadius,
                    Math.min(pillWidth, pillHeight) * 0.5f);

            canvas.save();
            canvas.translate(pillX, pillY);

            if (!hoverOnly) {
                // Soft ambient shadow beneath the floating capsule during press/drag.
                shadowRect.set(
                        -shadowExpand,
                        shadowOffsetY * 0.45f,
                        pillWidth + shadowExpand,
                        pillHeight + shadowOffsetY * 1.45f
                );
                float shadowRadius = radius + shadowExpand;
                canvas.drawRoundRect(shadowRect, shadowRadius, shadowRadius, shadowPaint);
            }

            // Scale vertical shaders to the live pill height with zero allocations.
            verticalMatrix.setScale(1f, pillHeight);
            bodyGradient.setLocalMatrix(verticalMatrix);
            borderGradient.setLocalMatrix(verticalMatrix);
            innerRimGradient.setLocalMatrix(verticalMatrix);

            pillRect.set(0f, 0f, pillWidth, pillHeight);
            canvas.drawRoundRect(pillRect, radius, radius, fillPaint);

            // Velocity-shifted specular sheen inside the capsule.
            specularMatrix.setScale(pillWidth * 0.58f, pillHeight * 0.68f);
            specularMatrix.postTranslate(
                    pillWidth * (0.5f + velocityNorm * 0.24f),
                    pillHeight * 0.26f
            );
            specularGradient.setLocalMatrix(specularMatrix);
            canvas.drawRoundRect(pillRect, radius, radius, specularPaint);

            // Keep hover subtle without a heavy double-indicator outline.
            if (!hoverOnly) {
                float halfStroke = strokeWidth * 0.5f;
                borderRect.set(halfStroke, halfStroke,
                        pillWidth - halfStroke, pillHeight - halfStroke);
                float borderRadius = Math.max(0f, radius - halfStroke);
                canvas.drawRoundRect(borderRect, borderRadius, borderRadius, borderPaint);
            }

            float innerInset = strokeWidth * 1.35f;
            if (pillWidth > innerInset * 2f + 2f && pillHeight > innerInset * 2f + 2f) {
                innerRect.set(innerInset, innerInset,
                        pillWidth - innerInset, pillHeight - innerInset);
                float innerRadius = Math.max(0f, radius - innerInset);
                canvas.drawRoundRect(innerRect, innerRadius, innerRadius, innerRimPaint);
            }

            canvas.restore();
        }

        private float dpF(float value) {
            return TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    value,
                    getResources().getDisplayMetrics()
            );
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
