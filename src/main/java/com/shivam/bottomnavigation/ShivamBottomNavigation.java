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
import android.os.Build;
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

    private static final long SELECTION_ANIMATION_BASE_DURATION = 370L;
    private static final long RESELECT_ANIMATION_DURATION = 340L;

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
    private float barAlpha = 1f;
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
    private static final float GLASS_POSITION_ZETA = 0.84f;
    private static final float GLASS_WIDTH_OMEGA = 22f;
    private static final float GLASS_WIDTH_ZETA = 0.96f;
    private static final float GLASS_MAX_STRETCH = 0.22f;
    private static final float GLASS_MAX_SQUASH_Y = 0.07f;
    private static final float GLASS_MAX_ITEM_SCALE = 0.055f;
    private static final float GLASS_MAX_ITEM_LIFT_DP = 2.0f;
    private static final float GLASS_MAX_ITEM_PULL_DP = 1.8f;
    private static final float GLASS_MAX_EDGE_PULL_DP = 2.5f;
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
    private float glassInteractionStrength = 0f;
    private float glassTargetInteractionStrength = 0f;
    private float glassCurrentScale = 1.0f;
    private float glassTargetScale = 1.0f;
    private float glassEdgeOffsetCurrentX = 0f;
    private float glassEdgeOffsetTargetX = 0f;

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

        barAlpha = clamp(a.getFloat(
                R.styleable.CustomBottomNavigation_cbnBarAlpha,
                1f
        ), 0f, 1f);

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
        cancelGlassInteraction(false);

        itemsContainer.removeAllViews();

        itemViews.clear();
        itemIcons.clear();
        itemTitles.clear();
        menuItems.clear();

        selectedPosition = -1;
        selectedItemId = View.NO_ID;
        indicatorInitialized = false;

        indicator.setVisibility(View.INVISIBLE);
        if (liquidGlassView != null) {
            liquidGlassView.clearPill();
            liquidGlassView.setVisibility(View.INVISIBLE);
        }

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
                    && !glassLoopRunning && indicatorInitialized) {
                updateIndicatorFromSelectedItem();
            }
        });

        itemIcons.add(icon);
        itemTitles.add(title);

        item.setOnClickListener(v -> {
            if (!isPositionEnabled(position)) return;
            if (selectedPosition == position) {
                animateReselectPulse(position);
                return;
            }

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

        if (!wasActive && !glassLoopRunning) {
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
            if (!hoverActive && !glassLoopRunning) {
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
                if (!liquidGlassEffectEnabled && !glassLoopRunning) {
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
        if (!indicatorInitialized) {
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

        float maxEdgePull = dp(GLASS_MAX_EDGE_PULL_DP);
        if (count == 1 || x <= firstCenter) {
            float overshoot = (x - firstCenter) / Math.max(1f, first.width * 0.15f);
            glassEdgeOffsetTargetX = clamp(overshoot, -1f, 0f) * maxEdgePull;
            glassTargetCenterX = firstCenter + (x - firstCenter) * 0.30f;
            glassTargetWidth = first.width;
            return;
        }

        if (x >= lastCenter) {
            float overshoot = (x - lastCenter) / Math.max(1f, last.width * 0.15f);
            glassEdgeOffsetTargetX = clamp(overshoot, 0f, 1f) * maxEdgePull;
            glassTargetCenterX = lastCenter + (x - lastCenter) * 0.30f;
            glassTargetWidth = last.width;
            return;
        }

        glassEdgeOffsetTargetX = 0f;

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
        boolean active = liquidGlassEffectEnabled
                && (hoverActive || (touchActive && !touchOutOfVerticalBounds));
        glassTargetInteractionStrength = active ? 1f : 0f;
        glassTargetScale = (touchActive && !touchOutOfVerticalBounds && liquidGlassEffectEnabled)
                ? 1.04f
                : 1.0f;
        if (!active) {
            glassEdgeOffsetTargetX = 0f;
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
        } else {
            glassEdgeOffsetTargetX = 0f;
            if (selectedPosition >= 0 && selectedPosition < itemViews.size()) {
                IndicatorBounds selectedBounds =
                        getIndicatorBounds(itemViews.get(selectedPosition));
                if (selectedBounds != null) {
                    glassTargetCenterX = selectedBounds.x + selectedBounds.width * 0.5f;
                    glassTargetWidth = selectedBounds.width;
                    glassHeight = selectedBounds.height;
                }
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

        float strengthRate = glassTargetInteractionStrength > glassInteractionStrength ? 18f : 12f;
        float strengthStep = 1f - (float) Math.exp(-strengthRate * dt);
        glassInteractionStrength +=
                (glassTargetInteractionStrength - glassInteractionStrength) * strengthStep;

        float scaleStep = 1f - (float) Math.exp(-16f * dt);
        glassCurrentScale += (glassTargetScale - glassCurrentScale) * scaleStep;

        float edgeStep = 1f - (float) Math.exp(-15f * dt);
        glassEdgeOffsetCurrentX += (glassEdgeOffsetTargetX - glassEdgeOffsetCurrentX) * edgeStep;
        if (itemsContainer != null) {
            itemsContainer.setTranslationX(glassEdgeOffsetCurrentX);
        }

        renderGlassAndIndicatorFrame();

        boolean settled = Math.abs(glassTargetCenterX - glassCurrentCenterX) < 0.25f
                && Math.abs(glassVelocityX) < 2f
                && Math.abs(glassTargetWidth - glassCurrentWidth) < 0.25f
                && Math.abs(glassWidthVelocity) < 2f
                && Math.abs(glassTargetInteractionStrength - glassInteractionStrength) < 0.005f
                && Math.abs(glassTargetScale - glassCurrentScale) < 0.002f
                && Math.abs(glassEdgeOffsetTargetX - glassEdgeOffsetCurrentX) < 0.15f;

        if (settled) {
            glassCurrentCenterX = glassTargetCenterX;
            glassCurrentWidth = glassTargetWidth;
            glassVelocityX = 0f;
            glassWidthVelocity = 0f;
            glassInteractionStrength = glassTargetInteractionStrength;
            glassCurrentScale = glassTargetScale;
            glassEdgeOffsetCurrentX = glassEdgeOffsetTargetX;
            if (itemsContainer != null) {
                itemsContainer.setTranslationX(glassEdgeOffsetCurrentX);
            }
            renderGlassAndIndicatorFrame();
            stopGlassLoop();
            if (!activeInteraction) {
                resetItemTransforms();
            }
            return;
        }

        Choreographer.getInstance().postFrameCallback(glassFrameCallback);
    }

    private void renderGlassAndIndicatorFrame() {
        if (glassHeight <= 0f || glassCurrentWidth <= 0f) return;

        float speedRef = Math.max(dp(GLASS_VELOCITY_REF_DP), 1f);
        float signedVel = clamp(glassVelocityX / speedRef, -1f, 1f);
        float speedNorm = Math.abs(signedVel);

        float pillWidth = Math.max(1f,
                glassCurrentWidth * (1f + GLASS_MAX_STRETCH * speedNorm) * glassCurrentScale);
        float pillHeight = Math.max(1f,
                glassHeight * (1f - GLASS_MAX_SQUASH_Y * speedNorm) * glassCurrentScale);
        float pillX = glassCurrentCenterX + glassEdgeOffsetCurrentX - pillWidth * 0.5f;
        float pillY = indicatorMarginTop + (glassHeight - pillHeight) * 0.5f;

        float motionEnergy = clamp(speedNorm * 1.15f + glassInteractionStrength * 0.30f, 0f, 1f);
        float shimmerPos = clamp(0.5f + signedVel * 0.42f, 0.08f, 0.92f);
        float shimmerAlpha = clamp(speedNorm * 0.72f, 0f, 0.72f);

        if (useLiquidGlassAsIndicator() || indicatorPreviewActive) {
            renderUnifiedIndicator(pillX, pillY, pillWidth, pillHeight,
                    signedVel, motionEnergy, shimmerPos, shimmerAlpha, 0f, 0f);
            updateItemProximityLift(glassCurrentCenterX, glassInteractionStrength, -1);
        } else if (liquidGlassEffectEnabled && glassInteractionStrength > 0.005f) {
            renderUnifiedIndicator(pillX, pillY, pillWidth, pillHeight,
                    signedVel, motionEnergy, shimmerPos, shimmerAlpha, 0f, 0f);
            updateItemProximityLift(glassCurrentCenterX, glassInteractionStrength, -1);
        }
    }

    private void updateItemProximityLift(float capsuleCenterX,
                                         float strength,
                                         int excludePosition) {
        float maxPull = dp(GLASS_MAX_ITEM_PULL_DP);
        for (int i = 0; i < itemViews.size(); i++) {
            View item = itemViews.get(i);
            if (i == excludePosition) continue;
            if (!liquidGlassEffectEnabled || strength <= 0.005f || !isPositionEnabled(i)
                    || item.getWidth() <= 0) {
                if (item.getScaleX() != 1f) item.setScaleX(1f);
                if (item.getScaleY() != 1f) item.setScaleY(1f);
                if (item.getTranslationX() != 0f) item.setTranslationX(0f);
                if (item.getTranslationY() != 0f) item.setTranslationY(0f);
                continue;
            }

            float itemCenter = itemsContainer.getLeft() + item.getLeft()
                    + item.getWidth() * 0.5f;
            float radius = Math.max(item.getWidth() * 0.85f, dp(52));
            float delta = capsuleCenterX - itemCenter;
            float dist = Math.abs(delta);
            float raw = Math.max(0f, 1f - dist / radius);
            float smooth = raw * raw * (3f - 2f * raw);
            float lift = smooth * strength;

            // Gentle tactile dip while finger presses down directly before dragging.
            boolean pressedBeforeDrag = touchActive && !touchDragged
                    && !touchOutOfVerticalBounds && i == touchDownPosition;
            float scale = pressedBeforeDrag
                    ? (1f - 0.04f * strength)
                    : (1f + GLASS_MAX_ITEM_SCALE * lift);
            float ty = pressedBeforeDrag
                    ? dp(0.8f) * strength
                    : -dp(GLASS_MAX_ITEM_LIFT_DP) * lift;
            // Subtle magnetic horizontal lean toward the gliding liquid capsule.
            float pullNorm = clamp(delta / Math.max(1f, radius * 0.65f), -1f, 1f);
            float tx = pressedBeforeDrag ? 0f : (pullNorm * maxPull * lift);

            item.setScaleX(scale);
            item.setScaleY(scale);
            item.setTranslationX(tx);
            item.setTranslationY(ty);
        }
    }

    private void cancelGlassInteraction(boolean restoreIndicator) {
        stopGlassLoop();
        hoverActive = false;
        touchActive = false;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        indicatorPreviewActive = false;
        touchDownPosition = -1;
        glassInteractionStrength = 0f;
        glassTargetInteractionStrength = 0f;
        glassVelocityX = 0f;
        glassWidthVelocity = 0f;
        glassCurrentScale = 1.0f;
        glassTargetScale = 1.0f;
        glassEdgeOffsetCurrentX = 0f;
        glassEdgeOffsetTargetX = 0f;
        resetItemTransforms();
        if (restoreIndicator && indicatorInitialized) {
            updateIndicatorFromSelectedItem();
        } else if (!restoreIndicator && !useLiquidGlassAsIndicator() && liquidGlassView != null) {
            liquidGlassView.clearPill();
            liquidGlassView.setVisibility(View.INVISIBLE);
        }
    }

    private void resetItemTransforms() {
        if (itemsContainer != null && itemsContainer.getTranslationX() != 0f) {
            itemsContainer.setTranslationX(0f);
        }
        for (int i = 0; i < itemViews.size(); i++) {
            View item = itemViews.get(i);
            item.animate().cancel();
            item.setPressed(false);
            item.setScaleX(1f);
            item.setScaleY(1f);
            item.setTranslationX(0f);
            item.setTranslationY(0f);
            item.setTranslationZ(0f);
            if (i < itemIcons.size()) {
                ImageView icon = itemIcons.get(i);
                icon.setScaleX(1f);
                icon.setScaleY(1f);
                icon.setTranslationX(0f);
                icon.setTranslationY(0f);
            }
            if (i < itemTitles.size()) {
                TextView title = itemTitles.get(i);
                title.setAlpha(1f);
                title.setScaleX(1f);
                title.setScaleY(1f);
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
        icon.setTranslationX(0f);

        title.setTextColor(
                selected ? selectedTextColor : textColor
        );
        title.setAlpha(1f);
        title.setScaleX(1f);
        title.setScaleY(1f);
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

        final boolean hasActiveCapsule = indicatorInitialized && glassCurrentWidth > 0f;
        final float fromCenter = hasActiveCapsule
                ? glassCurrentCenterX
                : indicator.getTranslationX()
                + (((FrameLayout.LayoutParams) indicator.getLayoutParams()).width > 0
                ? ((FrameLayout.LayoutParams) indicator.getLayoutParams()).width * 0.5f
                : endBounds.width * 0.5f);
        final float fromWidth = hasActiveCapsule
                ? glassCurrentWidth
                : (((FrameLayout.LayoutParams) indicator.getLayoutParams()).width > 0
                ? ((FrameLayout.LayoutParams) indicator.getLayoutParams()).width
                : endBounds.width);
        final float fromLeft = fromCenter - fromWidth * 0.5f;
        final float fromRight = fromCenter + fromWidth * 0.5f;

        // Hand off seamlessly from any active hover/drag loop into the selection spring.
        stopGlassLoop();
        touchActive = false;
        touchDragged = false;
        touchOutOfVerticalBounds = false;
        indicatorPreviewActive = false;
        touchDownPosition = -1;
        glassInteractionStrength = 0f;
        glassTargetInteractionStrength = 0f;
        glassCurrentScale = 1.0f;
        glassTargetScale = 1.0f;
        glassEdgeOffsetCurrentX = 0f;
        glassEdgeOffsetTargetX = 0f;
        if (itemsContainer != null) {
            itemsContainer.setTranslationX(0f);
        }

        final float finalToCenter = endBounds.x + endBounds.width * 0.5f;
        final float travelDir = finalToCenter >= fromCenter ? 1f : -1f;
        final boolean hasPrevious = previousPosition >= 0
                && previousPosition < count
                && previousPosition != position;
        final int tabSpan = hasPrevious ? Math.abs(position - previousPosition) : 1;
        final long duration = SELECTION_ANIMATION_BASE_DURATION
                + Math.min(110L, tabSpan * 32L);

        if (textVisibility == 1) {
            TextView activeTitle = itemTitles.get(position);
            activeTitle.setAlpha(0f);
            activeTitle.setScaleX(0.88f);
            activeTitle.setScaleY(0.88f);
            activeTitle.setTranslationY(dp(5f));
        }

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        selectionAnimator = animator;
        animator.setDuration(duration);
        animator.setInterpolator(new LinearInterpolator());

        animator.addUpdateListener(valueAnimator -> {
            if (selectionAnimator != animator) return;

            float fraction = (float) valueAnimator.getAnimatedValue();
            float weightT = liquidSpring(fraction, 0.76f, 9.6f);

            // Asymmetric leading/trailing edge curves create a fluid droplet slide
            // where the front reaches ahead and the tail catches up smoothly.
            float leadLinear = clamp(fraction / 0.76f, 0f, 1f);
            float trailLinear = clamp((fraction - 0.08f) / 0.88f, 0f, 1f);
            float leadT = liquidSpring(leadLinear, 0.68f, 10.2f);
            float trailT = liquidSpring(trailLinear, 0.74f, 9.8f);
            float leadSlope = liquidSpringSlope(leadLinear, 0.68f, 10.2f);

            float[] currentWeights = new float[count];
            for (int i = 0; i < count; i++) {
                currentWeights[i] = Math.max(0.5f, startWeights[i]
                        + (endWeights[i] - startWeights[i]) * weightT);
            }
            applyItemWeights(currentWeights);

            IndicatorBounds liveTarget =
                    computeBoundsFromWeights(position, currentWeights, boundsHeight);
            if (liveTarget != null) {
                float toLeft = liveTarget.x;
                float toRight = liveTarget.x + liveTarget.width;
                float toCenter = liveTarget.x + liveTarget.width * 0.5f;

                float pillLeft;
                float pillRight;
                if (toCenter >= fromCenter) {
                    pillLeft = fromLeft + (toLeft - fromLeft) * trailT;
                    pillRight = fromRight + (toRight - fromRight) * leadT;
                } else {
                    pillLeft = fromLeft + (toLeft - fromLeft) * leadT;
                    pillRight = fromRight + (toRight - fromRight) * trailT;
                }

                float minW = Math.min(fromWidth, liveTarget.width) * 0.65f;
                if (pillRight - pillLeft < minW) {
                    float mid = (pillLeft + pillRight) * 0.5f;
                    pillLeft = mid - minW * 0.5f;
                    pillRight = mid + minW * 0.5f;
                }

                float pillW = Math.max(1f, pillRight - pillLeft);
                float avgT = (leadT + trailT) * 0.5f;
                float baseW = fromWidth + (liveTarget.width - fromWidth) * avgT;
                float stretchRatio = Math.max(0f, (pillW - baseW) / Math.max(1f, baseW));

                // Volume-preserving vertical squash in flight + elastic jelly cushion on arrival.
                float flightSquash = clamp(stretchRatio * 0.16f, 0f, 0.09f);
                float arrivalPhase = clamp((fraction - 0.38f) / 0.58f, 0f, 1f);
                float arrivalCushion = arrivalPhase > 0f
                        ? (0.042f * (float) Math.sin(Math.PI * 1.5f * arrivalPhase)
                        * (float) Math.exp(-3.0f * arrivalPhase))
                        : 0f;
                float heightScale = clamp(1f - flightSquash + arrivalCushion, 0.90f, 1.045f);
                float pillH = Math.max(1f, boundsHeight * heightScale);
                float pillY = indicatorMarginTop + (boundsHeight - pillH) * 0.5f;

                float signedVel = clamp(travelDir * Math.max(0f, leadSlope) / 2.6f, -1f, 1f);
                float motionEnergy = clamp(
                        Math.abs(signedVel) * 0.9f
                                + (float) Math.sin(Math.PI * fraction) * 0.45f,
                        0f, 1f
                );

                // Diagonal caustic shimmer glides across the pill in the direction of travel.
                float shimmerPhase = clamp(fraction / 0.86f, 0f, 1f);
                float shimmerProgress = travelDir >= 0f ? shimmerPhase : (1f - shimmerPhase);
                float shimmerAlpha = (float) Math.sin(Math.PI * shimmerPhase) * 0.85f;

                // Subtle internal radial refraction bloom as the droplet cushions into place.
                float ripplePhase = clamp((fraction - 0.34f) / 0.62f, 0f, 1f);
                float rippleAlpha = ripplePhase > 0f
                        ? (float) Math.sin(Math.PI * ripplePhase) * 0.65f
                        : 0f;

                glassCurrentCenterX = pillLeft + pillW * 0.5f;
                glassCurrentWidth = pillW;
                glassHeight = boundsHeight;

                renderUnifiedIndicator(
                        pillLeft, pillY, pillW, pillH,
                        signedVel, motionEnergy,
                        shimmerProgress, shimmerAlpha,
                        ripplePhase, rippleAlpha
                );

                if (liquidGlassEffectEnabled) {
                    float waveStrength = (float) Math.sin(
                            Math.PI * clamp(fraction / 0.85f, 0f, 1f)) * 0.85f;
                    updateItemProximityLift(glassCurrentCenterX, waveStrength, position);
                }
            }

            // Smoothly rise, scale, and fade the newly selected title in as the tab expands.
            if (textVisibility == 1) {
                float titleReveal = clamp((weightT - 0.10f) / 0.72f, 0f, 1f);
                TextView activeTitle = itemTitles.get(position);
                activeTitle.setAlpha(titleReveal);
                float titleScale = 0.88f + 0.12f * titleReveal;
                activeTitle.setScaleX(titleScale);
                activeTitle.setScaleY(titleScale);
                activeTitle.setTranslationY(dp(5f) * (1f - titleReveal));
            }

            // Cross-fade colors + directional momentum nudge + two-beat elastic icon pop.
            float colorT = clamp((leadT + trailT) * 0.5f, 0f, 1f);
            int activeIconTint = lerpColor(iconColor, selectedIconColor, colorT);
            int activeTextTint = lerpColor(textColor, selectedTextColor, colorT);
            ImageView activeIcon = itemIcons.get(position);
            activeIcon.setImageTintList(ColorStateList.valueOf(activeIconTint));
            itemTitles.get(position).setTextColor(activeTextTint);

            float popPhase = clamp((fraction - 0.12f) / 0.82f, 0f, 1f);
            float iconPop = 1f + 0.16f * (float) Math.sin(Math.PI * 1.45f * popPhase)
                    * (float) Math.exp(-2.6f * popPhase);
            activeIcon.setScaleX(iconPop);
            activeIcon.setScaleY(iconPop);

            float nudgePhase = clamp((fraction - 0.18f) / 0.64f, 0f, 1f);
            float iconNudge = travelDir * dp(2.4f)
                    * (float) Math.sin(Math.PI * nudgePhase)
                    * (float) Math.exp(-2.2f * nudgePhase);
            activeIcon.setTranslationX(iconNudge);

            if (hasPrevious) {
                int prevIconTint = lerpColor(selectedIconColor, iconColor, colorT);
                int prevTextTint = lerpColor(selectedTextColor, textColor, colorT);
                ImageView prevIcon = itemIcons.get(previousPosition);
                prevIcon.setImageTintList(ColorStateList.valueOf(prevIconTint));
                itemTitles.get(previousPosition).setTextColor(prevTextTint);

                float dipPhase = clamp(fraction / 0.55f, 0f, 1f);
                float prevScale = 1f - 0.08f * (float) Math.sin(Math.PI * dipPhase);
                prevIcon.setScaleX(prevScale);
                prevIcon.setScaleY(prevScale);
            }
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (selectionAnimator != animator) return;
                selectionAnimator = null;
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
                    resetItemTransforms();
                    for (int i = 0; i < count; i++) {
                        updateItemStyle(i, i == selectedPosition);
                    }
                }
            }
        });
        animator.start();
    }

    /**
     * Plays a tactile Liquid Glass jelly squish, caustic shimmer sweep, internal
     * refraction ripple, and icon bounce when the active item is tapped again.
     */
    private void animateReselectPulse(int position) {
        if (!animationEnabled || !liquidGlassEffectEnabled
                || position < 0 || position >= itemViews.size()
                || selectionAnimator != null || !indicatorInitialized) {
            return;
        }

        IndicatorBounds bounds = getIndicatorBounds(itemViews.get(position));
        if (bounds == null) return;

        stopGlassLoop();
        final float baseCenterX = bounds.x + bounds.width * 0.5f;
        final float baseWidth = bounds.width;
        final float baseHeight = bounds.height;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        selectionAnimator = animator;
        animator.setDuration(RESELECT_ANIMATION_DURATION);
        animator.setInterpolator(new LinearInterpolator());

        animator.addUpdateListener(valueAnimator -> {
            if (selectionAnimator != animator) return;

            float fraction = (float) valueAnimator.getAnimatedValue();
            float wave = (float) Math.sin(Math.PI * 1.65f * fraction)
                    * (float) Math.exp(-3.0f * fraction);

            float scaleX = 1f + 0.055f * wave;
            float scaleY = 1f - 0.050f * wave;
            float pillW = Math.max(1f, baseWidth * scaleX);
            float pillH = Math.max(1f, baseHeight * scaleY);
            float pillX = baseCenterX - pillW * 0.5f;
            float pillY = indicatorMarginTop + (baseHeight - pillH) * 0.5f;

            float shimmerAlpha = (float) Math.sin(Math.PI * fraction) * 0.82f;
            float rippleAlpha = (float) Math.sin(Math.PI * fraction) * 0.72f;
            float motionEnergy = (float) Math.sin(Math.PI * fraction) * 0.85f;

            glassCurrentCenterX = baseCenterX;
            glassCurrentWidth = pillW;
            glassHeight = baseHeight;

            renderUnifiedIndicator(
                    pillX, pillY, pillW, pillH,
                    0f, motionEnergy,
                    fraction, shimmerAlpha,
                    fraction, rippleAlpha
            );

            ImageView activeIcon = itemIcons.get(position);
            float iconBounce = 1f + 0.11f * (float) Math.sin(Math.PI * 1.35f * fraction)
                    * (float) Math.exp(-2.4f * fraction);
            activeIcon.setScaleX(iconBounce);
            activeIcon.setScaleY(iconBounce);
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (selectionAnimator != animator) return;
                selectionAnimator = null;
                resetItemTransforms();
                updateIndicatorFromSelectedItem();
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                if (selectionAnimator == animator) {
                    selectionAnimator = null;
                    resetItemTransforms();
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


    private boolean useLiquidGlassAsIndicator() {
        return liquidGlassEffectEnabled && indicatorBackground == null;
    }

    private void renderUnifiedIndicator(float rawX, float rawY,
                                        float rawWidth, float rawHeight,
                                        float signedVel) {
        renderUnifiedIndicator(rawX, rawY, rawWidth, rawHeight,
                signedVel, 0f, 0f, 0f, 0f, 0f);
    }

    private void renderUnifiedIndicator(float rawX, float rawY,
                                        float rawWidth, float rawHeight,
                                        float signedVel,
                                        float motionEnergy,
                                        float shimmerProgress,
                                        float shimmerAlpha,
                                        float rippleProgress,
                                        float rippleAlpha) {
        if (rawWidth <= 0f || rawHeight <= 0f) return;
        indicatorInitialized = true;

        if (useLiquidGlassAsIndicator() && liquidGlassView != null) {
            boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            int leftPad = rtl ? indicatorPaddingEnd : indicatorPaddingStart;
            int rightPad = rtl ? indicatorPaddingStart : indicatorPaddingEnd;

            float paddedX = rawX + leftPad;
            float paddedY = rawY + indicatorPaddingTop;
            float paddedWidth = Math.max(1f, rawWidth - leftPad - rightPad);
            float paddedHeight = Math.max(1f,
                    rawHeight - indicatorPaddingTop - indicatorPaddingBottom);

            if (indicator != null && indicator.getVisibility() != View.INVISIBLE) {
                indicator.setVisibility(View.INVISIBLE);
            }
            liquidGlassView.setVisibility(
                    indicatorAlpha > 0.005f ? View.VISIBLE : View.INVISIBLE
            );
            liquidGlassView.updatePill(
                    paddedX,
                    paddedY,
                    paddedWidth,
                    paddedHeight,
                    indicatorRadius,
                    indicatorAlpha,
                    signedVel,
                    motionEnergy,
                    shimmerProgress,
                    shimmerAlpha,
                    rippleProgress,
                    rippleAlpha
            );
        } else {
            if (liquidGlassView != null && liquidGlassView.getVisibility() != View.INVISIBLE) {
                liquidGlassView.clearPill();
                liquidGlassView.setVisibility(View.INVISIBLE);
            }
            setIndicatorBounds(rawX, Math.round(rawWidth), Math.round(rawHeight));
            if (indicator != null) {
                indicator.setAlpha(indicatorAlpha);
            }
        }
    }

    /**
     * Positions the indicator from the selected item's real measured bounds.
     * This avoids rounding errors caused by calculating weighted widths manually.
     */
    private void updateIndicatorFromSelectedItem() {
        if (selectedPosition < 0 || selectedPosition >= itemViews.size()) return;
        if (selectionAnimator != null || glassLoopRunning) return;

        IndicatorBounds bounds = getIndicatorBounds(itemViews.get(selectedPosition));
        if (bounds == null) return;

        glassCurrentCenterX = bounds.x + bounds.width * 0.5f;
        glassCurrentWidth = bounds.width;
        glassHeight = bounds.height;
        glassCurrentScale = 1.0f;

        renderUnifiedIndicator(bounds.x, indicatorMarginTop, bounds.width, bounds.height, 0f);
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
            if (barAlpha < 1f) {
                drawable.setAlpha(Math.round(255f * barAlpha));
            }

            setBackground(drawable);

        } else {

            GradientDrawable drawable = new GradientDrawable();

            drawable.setColor(applyAlphaMultiplier(barColor, barAlpha));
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
            if (Math.round(Color.alpha(bgColor) * barAlpha) >= 128) {
                return isColorLight(bgColor);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                && barBackground instanceof GradientDrawable) {
            ColorStateList bgState = ((GradientDrawable) barBackground).getColor();
            if (bgState != null) {
                int bgColor = bgState.getColorForState(getDrawableState(), bgState.getDefaultColor());
                if (Math.round(Color.alpha(bgColor) * barAlpha) >= 128) {
                    return isColorLight(bgColor);
                }
            }
        }
        if (barBackground == null && Math.round(Color.alpha(barColor) * barAlpha) >= 128) {
            return isColorLight(barColor);
        }
        if (themeMode == THEME_LIGHT) return true;
        if (themeMode == THEME_DARK) return false;
        if (hasCustomSelectedIconColor && Color.alpha(selectedIconColor) >= 128) {
            return !isColorLight(selectedIconColor);
        }
        return !isDarkThemeActive(getContext());
    }

    private static int applyAlphaMultiplier(int color, float alphaFactor) {
        int newAlpha = Math.round(Color.alpha(color) * clamp(alphaFactor, 0f, 1f));
        return Color.argb(newAlpha, Color.red(color), Color.green(color), Color.blue(color));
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
            glassInteractionStrength = 0f;
            glassTargetInteractionStrength = 0f;
            resetItemTransforms();
            if (!indicatorPreviewActive) {
                stopGlassLoop();
            }
        }
        updateIndicatorFromSelectedItem();
    }

    /** Returns whether the Liquid Glass hover and drag interaction is enabled. */
    public boolean isLiquidGlassEffectEnabled() {
        return liquidGlassEffectEnabled;
    }

    /** Sets the indicator opacity in the range {@code [0.0, 1.0]}. */
    public void setIndicatorAlpha(float alpha) {
        indicatorAlpha = clamp(alpha, 0f, 1f);
        updateIndicatorFromSelectedItem();
    }

    /** Sets the navigation bar background opacity in the range {@code [0.0, 1.0]}. */
    public void setBarAlpha(float alpha) {
        barAlpha = clamp(alpha, 0f, 1f);
        updateBarBackground();
    }

    /** Returns the navigation bar background opacity in {@code [0.0, 1.0]}. */
    public float getBarAlpha() {
        return barAlpha;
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
        updateIndicatorFromSelectedItem();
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
        updateIndicatorFromSelectedItem();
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
        updateLiquidGlassStyle();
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
     * Renders the unified Liquid Glass capsule with adaptive light/dark frosted fill,
     * curved dome sheen, velocity-reactive specular reflection, diagonal caustic sweep,
     * internal landing refraction ripple, and a motion-reactive rim — with zero allocations per frame.
     */
    private static final class LiquidGlassView extends View {

        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint domeSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint specularPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final RectF pillRect = new RectF();
        private final RectF borderRect = new RectF();

        private final Matrix verticalMatrix = new Matrix();
        private final Matrix domeMatrix = new Matrix();
        private final Matrix specularMatrix = new Matrix();
        private final Matrix shimmerMatrix = new Matrix();
        private final Matrix rippleMatrix = new Matrix();

        private final float strokeWidth;

        private LinearGradient bodyGradient;
        private LinearGradient domeSheenGradient;
        private LinearGradient borderGradient;
        private LinearGradient shimmerGradient;
        private RadialGradient specularGradient;
        private RadialGradient rippleGradient;

        private boolean shadersInitialized = false;
        private boolean lightSurface = false;
        private int accentColor = Color.WHITE;

        private boolean hasPill = false;
        private float pillX;
        private float pillY;
        private float pillWidth;
        private float pillHeight;
        private float pillCornerRadius;
        private float velocityNorm;
        private float motionEnergy;
        private float shimmerProgress;
        private float shimmerAlpha;
        private float rippleProgress;
        private float rippleAlpha;

        LiquidGlassView(Context context) {
            super(context);
            setWillNotDraw(false);
            strokeWidth = dpF(1f);

            fillPaint.setStyle(Paint.Style.FILL);
            domeSheenPaint.setStyle(Paint.Style.FILL);
            specularPaint.setStyle(Paint.Style.FILL);
            shimmerPaint.setStyle(Paint.Style.FILL);
            ripplePaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(strokeWidth);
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
                int r = tintR;
                int g = tintG;
                int b = tintB;
                // Blend bright custom indicator colors toward deep smoked slate for a balanced glass pill on light bars.
                if (isColorLight(accentColor)) {
                    r = (tintR + 15 * 2) / 3;
                    g = (tintG + 23 * 2) / 3;
                    b = (tintB + 42 * 2) / 3;
                }

                int topBody = Color.argb(34, r, g, b);
                int midBody = Color.argb(48, r, g, b);
                int bottomBody = Color.argb(58, r, g, b);
                bodyGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] { topBody, midBody, bottomBody },
                        new float[] { 0f, 0.52f, 1f },
                        Shader.TileMode.CLAMP
                );

                domeSheenGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(48, 255, 255, 255),
                                Color.argb(14, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.5f, 1f },
                        Shader.TileMode.CLAMP
                );

                borderGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(52, 15, 23, 42),
                                Color.argb(38, 15, 23, 42),
                                Color.argb(76, 15, 23, 42)
                        },
                        new float[] { 0f, 0.5f, 1f },
                        Shader.TileMode.CLAMP
                );

                specularGradient = new RadialGradient(
                        0f, 0f, 1f,
                        new int[] {
                                Color.argb(72, 255, 255, 255),
                                Color.argb(22, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.55f, 1f },
                        Shader.TileMode.CLAMP
                );

                shimmerGradient = new LinearGradient(
                        -0.5f, 0f, 0.5f, 0f,
                        new int[] {
                                Color.TRANSPARENT,
                                Color.argb(115, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.5f, 1f },
                        Shader.TileMode.CLAMP
                );

                rippleGradient = new RadialGradient(
                        0f, 0f, 1f,
                        new int[] {
                                Color.TRANSPARENT,
                                Color.argb(72, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.68f, 1f },
                        Shader.TileMode.CLAMP
                );
            } else {
                int topBody = Color.argb(66, 255, 255, 255);
                int midBody = Color.argb(46,
                        (255 * 2 + tintR) / 3,
                        (255 * 2 + tintG) / 3,
                        (255 * 2 + tintB) / 3);
                int bottomBody = Color.argb(28, 255, 255, 255);
                bodyGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] { topBody, midBody, bottomBody },
                        new float[] { 0f, 0.52f, 1f },
                        Shader.TileMode.CLAMP
                );

                domeSheenGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(42, 255, 255, 255),
                                Color.argb(12, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.5f, 1f },
                        Shader.TileMode.CLAMP
                );

                borderGradient = new LinearGradient(
                        0f, 0f, 0f, 1f,
                        new int[] {
                                Color.argb(150, 255, 255, 255),
                                Color.argb(50, 255, 255, 255),
                                Color.argb(92, 255, 255, 255)
                        },
                        new float[] { 0f, 0.5f, 1f },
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

                shimmerGradient = new LinearGradient(
                        -0.5f, 0f, 0.5f, 0f,
                        new int[] {
                                Color.TRANSPARENT,
                                Color.argb(110, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.5f, 1f },
                        Shader.TileMode.CLAMP
                );

                rippleGradient = new RadialGradient(
                        0f, 0f, 1f,
                        new int[] {
                                Color.TRANSPARENT,
                                Color.argb(66, 255, 255, 255),
                                Color.TRANSPARENT
                        },
                        new float[] { 0f, 0.68f, 1f },
                        Shader.TileMode.CLAMP
                );
            }

            fillPaint.setShader(bodyGradient);
            domeSheenPaint.setShader(domeSheenGradient);
            borderPaint.setShader(borderGradient);
            specularPaint.setShader(specularGradient);
            shimmerPaint.setShader(shimmerGradient);
            ripplePaint.setShader(rippleGradient);
            invalidate();
        }

        void updatePill(float x, float y, float width, float height,
                        float cornerRadius, float alpha,
                        float velocityNorm, float motionEnergy,
                        float shimmerProgress, float shimmerAlpha,
                        float rippleProgress, float rippleAlpha) {
            this.hasPill = true;
            this.pillX = x;
            this.pillY = y;
            this.pillWidth = width;
            this.pillHeight = height;
            this.pillCornerRadius = cornerRadius;
            this.velocityNorm = velocityNorm;
            this.motionEnergy = motionEnergy;
            this.shimmerProgress = shimmerProgress;
            this.shimmerAlpha = shimmerAlpha;
            this.rippleProgress = rippleProgress;
            this.rippleAlpha = rippleAlpha;
            setAlpha(alpha);
            invalidate();
        }

        void clearPill() {
            this.hasPill = false;
            this.motionEnergy = 0f;
            this.shimmerAlpha = 0f;
            this.rippleAlpha = 0f;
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

            // Scale vertical shaders to the live pill height with zero allocations.
            verticalMatrix.setScale(1f, pillHeight);
            bodyGradient.setLocalMatrix(verticalMatrix);
            borderGradient.setLocalMatrix(verticalMatrix);

            pillRect.set(0f, 0f, pillWidth, pillHeight);
            canvas.drawRoundRect(pillRect, radius, radius, fillPaint);

            // Subtle curved top-edge dome sheen strictly inside the pill.
            domeMatrix.setScale(1f, pillHeight * 0.44f);
            domeSheenGradient.setLocalMatrix(domeMatrix);
            canvas.drawRoundRect(pillRect, radius, radius, domeSheenPaint);

            // Velocity-shifted radial specular reflection inside the capsule.
            specularMatrix.setScale(pillWidth * 0.58f, pillHeight * 0.68f);
            specularMatrix.postTranslate(
                    pillWidth * (0.5f + velocityNorm * 0.26f),
                    pillHeight * 0.26f
            );
            specularGradient.setLocalMatrix(specularMatrix);
            canvas.drawRoundRect(pillRect, radius, radius, specularPaint);

            // Diagonal caustic shimmer sweep during motion and selection.
            if (shimmerAlpha > 0.005f) {
                shimmerMatrix.setScale(pillWidth * 0.42f, pillHeight);
                shimmerMatrix.postRotate(22f);
                float shimmerCenterX = pillWidth * (-0.15f + shimmerProgress * 1.30f);
                shimmerMatrix.postTranslate(shimmerCenterX, pillHeight * 0.5f);
                shimmerGradient.setLocalMatrix(shimmerMatrix);
                shimmerPaint.setAlpha(Math.round(255f * clamp(shimmerAlpha, 0f, 1f)));
                canvas.drawRoundRect(pillRect, radius, radius, shimmerPaint);
            }

            // Internal radial refraction ripple on arrival and re-tap.
            if (rippleAlpha > 0.005f) {
                float rx = pillWidth * (0.25f + rippleProgress * 0.78f);
                float ry = pillHeight * (0.45f + rippleProgress * 0.65f);
                rippleMatrix.setScale(rx, ry);
                rippleMatrix.postTranslate(pillWidth * 0.5f, pillHeight * 0.5f);
                rippleGradient.setLocalMatrix(rippleMatrix);
                ripplePaint.setAlpha(Math.round(255f * clamp(rippleAlpha, 0f, 1f)));
                canvas.drawRoundRect(pillRect, radius, radius, ripplePaint);
            }

            // Single crisp glass rim whose refraction subtly brightens in motion.
            borderPaint.setAlpha(Math.min(255, Math.round(215f + 40f * motionEnergy)));
            float halfStroke = strokeWidth * 0.5f;
            borderRect.set(halfStroke, halfStroke,
                    pillWidth - halfStroke, pillHeight - halfStroke);
            float borderRadius = Math.max(0f, radius - halfStroke);
            canvas.drawRoundRect(borderRect, borderRadius, borderRadius, borderPaint);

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
