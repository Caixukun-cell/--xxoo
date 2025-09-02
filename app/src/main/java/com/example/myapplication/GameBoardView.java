package com.example.myapplication;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

public class GameBoardView extends View {
    private static final float CELL_PADDING = 4f;
    private static final int MAX_HISTORY = 50; // 最大历史记录数
    
    private int boardSize = 8; // 默认大小，可以通过setBoardSize修改
    private Paint boardPaint;
    private Paint xPaint;
    private Paint oPaint;
    private Paint textPaint;
    private Paint headerPaint;
    private Paint borderPaint;
    private Paint warningPaint;
    private Paint dangerPaint;
    private Paint successPaint;
    private Paint hintGlowPaint;
    
    private float cellSize;
    private float headerSize;
    private Cell[][] board;
    private int[] rowXCount;
    private int[] rowOCount;
    private int[] colXCount;
    private int[] colOCount;
    private OnCellClickListener listener;
    private final int[] hintPosition = {-1, -1}; // 存储提示位置
    private float hintGlowRadius = 0f;
    private ValueAnimator hintAnimator;
    private List<BoardState> history;
    private int currentHistoryIndex;
    private boolean isRestoringState;
    private int lastModifiedRow = -1;
    private int lastModifiedCol = -1;

    public GameBoardView(Context context) {
        super(context);
        init();
    }

    public GameBoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        boardPaint = new Paint();
        boardPaint.setColor(ContextCompat.getColor(getContext(), R.color.white));
        boardPaint.setStyle(Paint.Style.FILL);

        xPaint = new Paint();
        xPaint.setColor(ContextCompat.getColor(getContext(), R.color.primary));
        xPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24, 
            getResources().getDisplayMetrics()));
        xPaint.setTextAlign(Paint.Align.CENTER);
        xPaint.setStyle(Paint.Style.FILL);
        xPaint.setFakeBoldText(true);

        oPaint = new Paint();
        oPaint.setColor(ContextCompat.getColor(getContext(), R.color.secondary));
        oPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24,
            getResources().getDisplayMetrics()));
        oPaint.setTextAlign(Paint.Align.CENTER);
        oPaint.setStyle(Paint.Style.FILL);
        oPaint.setFakeBoldText(true);

        textPaint = new Paint();
        textPaint.setColor(ContextCompat.getColor(getContext(), R.color.primary_variant));
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14,
            getResources().getDisplayMetrics()));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        headerPaint = new Paint();
        headerPaint.setColor(ContextCompat.getColor(getContext(), R.color.neutral));
        headerPaint.setAlpha(10); // 降低背景透明度，让文字更醒目
        headerPaint.setStyle(Paint.Style.FILL);

        borderPaint = new Paint();
        borderPaint.setColor(ContextCompat.getColor(getContext(), R.color.border));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f);

        warningPaint = new Paint();
        warningPaint.setColor(ContextCompat.getColor(getContext(), R.color.warning));
        warningPaint.setStyle(Paint.Style.STROKE);
        warningPaint.setStrokeWidth(4f);

        dangerPaint = new Paint();
        dangerPaint.setColor(ContextCompat.getColor(getContext(), R.color.danger));
        dangerPaint.setStyle(Paint.Style.STROKE);
        dangerPaint.setStrokeWidth(4f);

        successPaint = new Paint();
        successPaint.setColor(ContextCompat.getColor(getContext(), R.color.success));
        successPaint.setStyle(Paint.Style.STROKE);
        successPaint.setStrokeWidth(4f);

        hintGlowPaint = new Paint();
        hintGlowPaint.setStyle(Paint.Style.FILL);

        board = new Cell[boardSize][boardSize];
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                board[i][j] = new Cell();
            }
        }

        rowXCount = new int[boardSize];
        rowOCount = new int[boardSize];
        colXCount = new int[boardSize];
        colOCount = new int[boardSize];

        // 确保视图可以接收点击事件
        setClickable(true);
        setFocusable(true);

        history = new ArrayList<>();
        currentHistoryIndex = -1;
        isRestoringState = false;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        headerSize = width / 10f;
        cellSize = (width - headerSize) / boardSize;
        int height = (int) (headerSize + cellSize * boardSize);
        setMeasuredDimension(width, height);
    }

    @SuppressLint("DrawAllocation")
    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        // 绘制列标题
        for (int j = 0; j < boardSize; j++) {
            float x = headerSize + j * cellSize;
            float y = 0;
            drawHeader(canvas, x, y, colXCount[j], colOCount[j], true);
            
            // 检查列状态并绘制提示
            HeaderStatus colStatus = checkColumnStatus(j);
            if (colStatus == HeaderStatus.SUCCESS) {
                canvas.drawRect(x + CELL_PADDING, CELL_PADDING,
                        x + cellSize - CELL_PADDING, headerSize - CELL_PADDING, successPaint);
            } else if (colStatus != HeaderStatus.NORMAL) {
                Paint paint = colStatus == HeaderStatus.WARNING ? warningPaint : dangerPaint;
                canvas.drawRect(x + CELL_PADDING, CELL_PADDING,
                        x + cellSize - CELL_PADDING, headerSize - CELL_PADDING, paint);
            }
        }

        // 绘制行标题
        for (int i = 0; i < boardSize; i++) {
            float x = 0;
            float y = headerSize + i * cellSize;
            drawHeader(canvas, x, y, rowXCount[i], rowOCount[i], false);
            
            // 检查行状态并绘制提示
            HeaderStatus rowStatus = checkRowStatus(i);
            if (rowStatus == HeaderStatus.SUCCESS) {
                canvas.drawRect(CELL_PADDING, y + CELL_PADDING,
                        headerSize - CELL_PADDING, y + cellSize - CELL_PADDING, successPaint);
            } else if (rowStatus != HeaderStatus.NORMAL) {
                Paint paint = rowStatus == HeaderStatus.WARNING ? warningPaint : dangerPaint;
                canvas.drawRect(CELL_PADDING, y + CELL_PADDING,
                        headerSize - CELL_PADDING, y + cellSize - CELL_PADDING, paint);
            }
        }

        // 绘制棋盘格子
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                float left = headerSize + j * cellSize + CELL_PADDING;
                float top = headerSize + i * cellSize + CELL_PADDING;
                float right = left + cellSize - 2 * CELL_PADDING;
                float bottom = top + cellSize - 2 * CELL_PADDING;

                // 如果是提示格子，先绘制发光效果
                if (i == hintPosition[0] && j == hintPosition[1] && hintGlowRadius > 0) {
                    float centerX = (left + right) / 2;
                    float centerY = (top + bottom) / 2;
                    
                    // 创建渐变发光效果
                    int glowColor = ContextCompat.getColor(getContext(), R.color.hint_glow);
                    int shadowColor = ContextCompat.getColor(getContext(), R.color.hint_shadow);
                    
                    // 内层发光
                    hintGlowPaint.setShader(new RadialGradient(
                            centerX, centerY,
                            hintGlowRadius * 0.7f,
                            new int[]{glowColor, glowColor & 0x00FFFFFF},
                            new float[]{0.2f, 1f},
                            Shader.TileMode.CLAMP));
                    canvas.drawCircle(centerX, centerY, hintGlowRadius * 0.7f, hintGlowPaint);
                    
                    // 外层阴影
                    hintGlowPaint.setShader(new RadialGradient(
                            centerX, centerY,
                            hintGlowRadius,
                            new int[]{shadowColor & 0x20FFFFFF, shadowColor & 0x00FFFFFF},
                            new float[]{0.5f, 1f},
                            Shader.TileMode.CLAMP));
                    canvas.drawCircle(centerX, centerY, hintGlowRadius, hintGlowPaint);
                }

                // 绘制格子背景
                canvas.drawRect(left, top, right, bottom, boardPaint);
                
                // 如果是初始格子，绘制灰色背景
                if (board[i][j].isInitial) {
                    Paint initialPaint = new Paint();
                    initialPaint.setColor(ContextCompat.getColor(getContext(), R.color.neutral));
                    initialPaint.setAlpha(20);
                    canvas.drawRect(left, top, right, bottom, initialPaint);
                }
                
                // 检查是否有三连风险
                if (checkTripleWarning(i, j)) {
                    canvas.drawRect(left, top, right, bottom, warningPaint);
                }
                
                canvas.drawRect(left, top, right, bottom, borderPaint);

                // 绘制X或O
                if (board[i][j].value != null) {
                    Paint paint = board[i][j].value.equals("X") ? xPaint : oPaint;
                    Paint.FontMetrics fontMetrics = paint.getFontMetrics();
                    float textHeight = fontMetrics.bottom - fontMetrics.top;
                    float textOffset = (textHeight / 2) - fontMetrics.bottom;
                    float textY = (top + bottom) / 2 + textOffset;
                    
                    canvas.drawText(board[i][j].value,
                            (left + right) / 2,
                            textY,
                            paint);
                }
            }
        }
    }

    private void drawHeader(Canvas canvas, float x, float y, int xCount, int oCount, boolean isColumn) {
        float size = isColumn ? cellSize : headerSize;
        float otherSize = isColumn ? headerSize : cellSize;

        // 绘制背景
        canvas.drawRect(x + CELL_PADDING, y + CELL_PADDING,
                x + size - CELL_PADDING, y + otherSize - CELL_PADDING,
                headerPaint);
        canvas.drawRect(x + CELL_PADDING, y + CELL_PADDING,
                x + size - CELL_PADDING, y + otherSize - CELL_PADDING,
                borderPaint);

        // 分别绘制X和O的计数，让布局更加合理
        String xText = "X:" + xCount;
        String oText = "O:" + oCount;
        
        // 调整文字位置，使其在格子中居中
        Paint.FontMetrics fontMetrics = textPaint.getFontMetrics();
        float textHeight = fontMetrics.bottom - fontMetrics.top;
        float textOffset = (textHeight / 2) - fontMetrics.bottom;
        
        // 统一使用上下布局，不管是列标题还是行标题
        float xTextY = y + otherSize * 0.35f;
        float oTextY = y + otherSize * 0.75f;
        
        textPaint.setTextAlign(Paint.Align.CENTER);
        float centerX = x + size / 2;
        canvas.drawText(xText, centerX, xTextY + textOffset, textPaint);
        canvas.drawText(oText, centerX, oTextY + textOffset, textPaint);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();

            // 检查是否点击在棋盘格子内
            if (x > headerSize && y > headerSize) {
                int col = (int) ((x - headerSize) / cellSize);
                int row = (int) ((y - headerSize) / cellSize);

                if (row < boardSize && col < boardSize && listener != null) {
                    listener.onCellClick(row, col);
                    return true;
                }
            }
        }
        return true; // 返回true表示我们已经处理了这个事件
    }

    public void setCellValue(int row, int col, String value) {
        if (row < 0 || row >= boardSize || col < 0 || col >= boardSize) {
            return;
        }

        // 如果是初始格子且已经有值，不允许修改
        if (board[row][col].isInitial && board[row][col].value != null) {
            return;
        }

        // 保存旧值
        String oldValue = board[row][col].value;

        // 如果值没有变化，直接返回
        if ((oldValue == null && value == null) ||
            (oldValue != null && oldValue.equals(value))) {
            return;
        }

        // 更新计数
        if (oldValue != null) {
            if (oldValue.equals("X")) {
                rowXCount[row]--;
                colXCount[col]--;
            } else if (oldValue.equals("O")) {
                rowOCount[row]--;
                colOCount[col]--;
            }
        }

        // 更新值
        board[row][col].value = value;

        if (value != null) {
            if (value.equals("X")) {
                rowXCount[row]++;
                colXCount[col]++;
            } else if (value.equals("O")) {
                rowOCount[row]++;
                colOCount[col]++;
            }
        }

        // 如果不是在恢复状态且不是初始格子，考虑记录历史
        if (!isRestoringState && !board[row][col].isInitial) {
            // 只有在改变了不同格子时才记录历史
            if (row != lastModifiedRow || col != lastModifiedCol || history.isEmpty()) {
                // 删除当前位置之后的所有历史记录
                while (history.size() > currentHistoryIndex + 1) {
                    history.remove(history.size() - 1);
                }
                
                // 记录新状态
                BoardState newState = new BoardState(row, col, oldValue, value);
                history.add(newState);
                currentHistoryIndex++;
                
                // 如果历史记录超过最大值，删除最早的记录
                if (history.size() > MAX_HISTORY) {
                    history.remove(0);
                    currentHistoryIndex--;
                }

                // 更新最后修改的格子位置
                lastModifiedRow = row;
                lastModifiedCol = col;
            } else {
                // 如果是同一个格子，更新最后一个历史记录的newValue
                if (!history.isEmpty() && currentHistoryIndex >= 0) {
                    BoardState lastState = history.get(currentHistoryIndex);
                    history.set(currentHistoryIndex, 
                        new BoardState(row, col, lastState.previousValue, value));
                }
            }
        }

        invalidate();
    }

    public String getCellValue(int row, int col) {
        return board[row][col].value;
    }

    public void setInitialCell(int row, int col, boolean isInitial) {
        board[row][col].isInitial = isInitial;
    }

    public boolean isInitialCell(int row, int col) {
        return board[row][col].isInitial;
    }

    public void clearBoard() {
        // 检查是否有非初始格子需要清除
        boolean hasNonInitialValues = false;
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (!board[i][j].isInitial && board[i][j].value != null) {
                    hasNonInitialValues = true;
                    break;
                }
            }
            if (hasNonInitialValues) break;
        }

        // 如果没有需要清除的格子，直接返回
        if (!hasNonInitialValues) {
            return;
        }

        if (!isRestoringState) {
            // 删除当前位置之后的所有历史记录
            while (history.size() > currentHistoryIndex + 1) {
                history.remove(history.size() - 1);
            }
            
            // 记录清除操作为一个特殊的历史记录
            history.add(new BoardState(-1, -1, null, null));
            currentHistoryIndex++;
        }

        // 清除非初始格子
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (!board[i][j].isInitial) {
                    board[i][j].value = null;
                }
            }
        }

        // 重新计算所有格子的计数
        recalculateCounts();
        
        // 重置最后修改的格子位置
        lastModifiedRow = -1;
        lastModifiedCol = -1;

        invalidate();
    }

    private void recalculateCounts() {
        // 重置所有计数
        for (int i = 0; i < boardSize; i++) {
            rowXCount[i] = 0;
            rowOCount[i] = 0;
            colXCount[i] = 0;
            colOCount[i] = 0;
        }

        // 重新计算所有格子的计数
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (board[i][j].value != null) {
                    if (board[i][j].value.equals("X")) {
                        rowXCount[i]++;
                        colXCount[j]++;
                    } else if (board[i][j].value.equals("O")) {
                        rowOCount[i]++;
                        colOCount[j]++;
                    }
                }
            }
        }
    }

    public void setOnCellClickListener(OnCellClickListener listener) {
        this.listener = listener;
    }

    public interface OnCellClickListener {
        void onCellClick(int row, int col);
    }

    private static class Cell {
        String value;
        boolean isInitial;
    }

    private HeaderStatus checkRowStatus(int row) {
        int filledCount = 0;
        for (int j = 0; j < boardSize; j++) {
            if (board[row][j].value != null) filledCount++;
        }

        // 如果已经填满
        if (filledCount == boardSize) {
            // 检查是否有错误
            if (rowXCount[row] != rowOCount[row]) {
                return HeaderStatus.ERROR;
            }
            // 检查是否有重复的行
            for (int i = 0; i < boardSize; i++) {
                if (i != row && isRowSame(row, i)) {
                    return HeaderStatus.ERROR;
                }
            }
            // 如果没有错误，则标记为成功
            return HeaderStatus.SUCCESS;
        }
        // 如果未填满但数量已经不平衡
        else if (Math.abs(rowXCount[row] - rowOCount[row]) > boardSize - filledCount) {
            return HeaderStatus.ERROR;
        }
        // 如果差距接近临界值，显示警告
        else if (Math.abs(rowXCount[row] - rowOCount[row]) > (boardSize - filledCount) / 2) {
            return HeaderStatus.WARNING;
        }

        return HeaderStatus.NORMAL;
    }

    private HeaderStatus checkColumnStatus(int col) {
        int filledCount = 0;
        for (int i = 0; i < boardSize; i++) {
            if (board[i][col].value != null) filledCount++;
        }

        // 如果已经填满
        if (filledCount == boardSize) {
            // 检查是否有错误
            if (colXCount[col] != colOCount[col]) {
                return HeaderStatus.ERROR;
            }
            // 检查是否有重复的列
            for (int j = 0; j < boardSize; j++) {
                if (j != col && isColumnSame(col, j)) {
                    return HeaderStatus.ERROR;
                }
            }
            // 如果没有错误，则标记为成功
            return HeaderStatus.SUCCESS;
        }
        // 如果未填满但数量已经不平衡
        else if (Math.abs(colXCount[col] - colOCount[col]) > boardSize - filledCount) {
            return HeaderStatus.ERROR;
        }
        // 如果差距接近临界值，显示警告
        else if (Math.abs(colXCount[col] - colOCount[col]) > (boardSize - filledCount) / 2) {
            return HeaderStatus.WARNING;
        }

        return HeaderStatus.NORMAL;
    }

    private boolean checkTripleWarning(int row, int col) {
        if (board[row][col].value == null) return false;
        
        // 检查水平方向
        if (col > 0 && col < boardSize - 1) {
            String left = board[row][col-1].value;
            String right = board[row][col+1].value;
            if (left != null && right == null && left.equals(board[row][col].value)) return true;
            if (right != null && left == null && right.equals(board[row][col].value)) return true;
        }
        
        // 检查垂直方向
        if (row > 0 && row < boardSize - 1) {
            String up = board[row-1][col].value;
            String down = board[row+1][col].value;
            if (up != null && down == null && up.equals(board[row][col].value)) return true;
            if (down != null && up == null && down.equals(board[row][col].value)) return true;
        }
        
        return false;
    }

    private boolean isRowSame(int row1, int row2) {
        for (int j = 0; j < boardSize; j++) {
            String val1 = board[row1][j].value;
            String val2 = board[row2][j].value;
            if (val1 == null || val2 == null || !val1.equals(val2)) {
                return false;
            }
        }
        return true;
    }

    private boolean isColumnSame(int col1, int col2) {
        for (int i = 0; i < boardSize; i++) {
            String val1 = board[i][col1].value;
            String val2 = board[i][col2].value;
            if (val1 == null || val2 == null || !val1.equals(val2)) {
                return false;
            }
        }
        return true;
    }

    public void showHintEffect(int row, int col) {
        hintPosition[0] = row;
        hintPosition[1] = col;
        
        if (hintAnimator != null) {
            hintAnimator.cancel();
        }

        // 创建一个更复杂的动画序列
        ValueAnimator glowAnimator = ValueAnimator.ofFloat(0, cellSize);
        glowAnimator.setDuration(1500);
        glowAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        glowAnimator.setRepeatCount(2);
        glowAnimator.setRepeatMode(ValueAnimator.REVERSE);
        
        glowAnimator.addUpdateListener(animation -> {
            hintGlowRadius = (float) animation.getAnimatedValue();
            invalidate();
        });

        // 在动画结束时清除提示效果
        glowAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                hintPosition[0] = -1;
                hintPosition[1] = -1;
                hintGlowRadius = 0;
                invalidate();
            }
        });

        glowAnimator.start();
        hintAnimator = glowAnimator;
    }

    public boolean canUndo() {
        return currentHistoryIndex > 0 && !history.isEmpty();
    }

    public boolean canRedo() {
        return currentHistoryIndex < history.size() - 1 && !history.isEmpty();
    }

    public void undo() {
        if (!canUndo()) return;
        
        try {
            BoardState state = history.get(currentHistoryIndex);
            if (state != null) {
                int row = state.row;
                int col = state.col;
                
                if (row == -1 && col == -1) {
                    isRestoringState = true;
                    clearBoard();
                    isRestoringState = false;
                } else {
                    // 直接设置旧值，不经过setCellValue的历史记录逻辑
                    isRestoringState = true;
                    String previousValue = state.previousValue;
                    
                    // 更新计数
                    if (board[row][col].value != null) {
                        if (board[row][col].value.equals("X")) {
                            rowXCount[row]--;
                            colXCount[col]--;
                        } else if (board[row][col].value.equals("O")) {
                            rowOCount[row]--;
                            colOCount[col]--;
                        }
                    }

                    // 设置旧值
                    board[row][col].value = previousValue;

                    // 更新计数
                    if (previousValue != null) {
                        if (previousValue.equals("X")) {
                            rowXCount[row]++;
                            colXCount[col]++;
                        } else if (previousValue.equals("O")) {
                            rowOCount[row]++;
                            colOCount[col]++;
                        }
                    }

                    lastModifiedRow = row;
                    lastModifiedCol = col;
                    isRestoringState = false;
                }
            }
            currentHistoryIndex--;
        } catch (Exception e) {
            e.printStackTrace();
            isRestoringState = false;
        }
        
        invalidate();
    }

    public void redo() {
        if (!canRedo()) return;
        
        try {
            currentHistoryIndex++;
            BoardState state = history.get(currentHistoryIndex);
            if (state != null) {
                int row = state.row;
                int col = state.col;
                
                if (row == -1 && col == -1) {
                    isRestoringState = true;
                    clearBoard();
                    isRestoringState = false;
                } else {
                    // 直接设置新值，不经过setCellValue的历史记录逻辑
                    isRestoringState = true;
                    String newValue = state.newValue;
                    
                    // 更新计数
                    if (board[row][col].value != null) {
                        if (board[row][col].value.equals("X")) {
                            rowXCount[row]--;
                            colXCount[col]--;
                        } else if (board[row][col].value.equals("O")) {
                            rowOCount[row]--;
                            colOCount[col]--;
                        }
                    }

                    // 设置新值
                    board[row][col].value = newValue;

                    // 更新计数
                    if (newValue != null) {
                        if (newValue.equals("X")) {
                            rowXCount[row]++;
                            colXCount[col]++;
                        } else if (newValue.equals("O")) {
                            rowOCount[row]++;
                            colOCount[col]++;
                        }
                    }

                    lastModifiedRow = row;
                    lastModifiedCol = col;
                    isRestoringState = false;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            isRestoringState = false;
        }
        
        invalidate();
    }

    private void restoreState(BoardState state) {
        if (state == null) return;

        try {
            int row = state.row;
            int col = state.col;
            String value = state.previousValue;

            // 更新计数
            if (board[row][col].value != null) {
                if (board[row][col].value.equals("X")) {
                    rowXCount[row]--;
                    colXCount[col]--;
                } else if (board[row][col].value.equals("O")) {
                    rowOCount[row]--;
                    colOCount[col]--;
                }
            }

            // 恢复值
            board[row][col].value = value;

            // 更新计数
            if (value != null) {
                if (value.equals("X")) {
                    rowXCount[row]++;
                    colXCount[col]++;
                } else if (value.equals("O")) {
                    rowOCount[row]++;
                    colOCount[col]++;
                }
            }

            // 更新最后修改的格子位置
            lastModifiedRow = row;
            lastModifiedCol = col;
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        invalidate();
    }

    private enum HeaderStatus {
        NORMAL,
        WARNING,
        ERROR,
        SUCCESS
    }

    private static class BoardState {
        final int row;
        final int col;
        final String previousValue;
        final String newValue;

        BoardState(int row, int col, String previousValue, String newValue) {
            this.row = row;
            this.col = col;
            this.previousValue = previousValue;
            this.newValue = newValue;
        }

        @NonNull
        @SuppressLint("DefaultLocale")
        @Override
        public String toString() {
            return String.format("BoardState[row=%d, col=%d, prev=%s, new=%s]", 
                row, col, previousValue, newValue);
        }
    }

    private boolean statesAreEqual(Cell[][] currentBoard, BoardState historyState) {
        // 由于我们现在只比较单个格子的变化，这个方法不再需要
        return false;
    }

    public void clearHistory() {
        history.clear();
        currentHistoryIndex = -1;
        isRestoringState = false;
        lastModifiedRow = -1;
        lastModifiedCol = -1;
    }

    public void setBoardSize(int size) {
        this.boardSize = size;
        board = new Cell[boardSize][boardSize];
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                board[i][j] = new Cell();
            }
        }

        rowXCount = new int[boardSize];
        rowOCount = new int[boardSize];
        colXCount = new int[boardSize];
        colOCount = new int[boardSize];

        history.clear();
        currentHistoryIndex = -1;
        isRestoringState = false;
        lastModifiedRow = -1;
        lastModifiedCol = -1;

        requestLayout();
        invalidate();
    }
} 