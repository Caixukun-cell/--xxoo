package com.example.myapplication;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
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
    // 格子内边距
    private static final float CELL_PADDING = 4f;
    // 最大历史记录数
    private static final int MAX_HISTORY = 50; // 最大历史记录数
    
    // 棋盘大小
    private int boardSize = 8; // 默认大小，可以通过setBoardSize修改
    // 棋盘背景画笔
    private Paint boardPaint;
    // X画笔
    private Paint xPaint;
    // O画笔
    private Paint oPaint;
    // 文本画笔
    private Paint textPaint;
    // 标题画笔
    private Paint headerPaint;
    // 边框画笔
    private Paint borderPaint;
    // 警告画笔
    private Paint warningPaint;
    // 危险画笔
    private Paint dangerPaint;
    // 成功画笔
    private Paint successPaint;
    // 提示发光画笔
    private Paint hintGlowPaint;
    
    // 格子大小
    private float cellSize;
    // 标题大小
    private float headerSize;
    // 棋盘
    private Cell[][] board;
    // X计数
    private int[] rowXCount;
    // O计数
    private int[] rowOCount;
    // X计数
    private int[] colXCount;
    // O计数
    private int[] colOCount;
    // 单元格点击监听器
    private OnCellClickListener listener;
    // 提示位置
    private final int[] hintPosition = {-1, -1}; // 存储提示位置
    // 提示发光半径
    private float hintGlowRadius = 0f;
    // 提示动画
    private ValueAnimator hintAnimator;
    // 历史记录
    private List<BoardState> history;
    // 当前历史记录索引
    private int currentHistoryIndex;
    // 是否正在恢复状态
    private boolean isRestoringState;
    // 上次修改行
    private int lastModifiedRow = -1;
    // 上次修改列
    private int lastModifiedCol = -1;

    // 构造函数
    public GameBoardView(Context context) {
        super(context);
        // 初始化
        init();
    }

    // 构造函数
    public GameBoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    // 初始化
    private void init() {
        // 初始化棋盘背景画笔 - 现代化设计
        boardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置棋盘背景颜色为现代青绿色
        boardPaint.setColor(Color.parseColor("#F8FFFF"));
        boardPaint.setStyle(Paint.Style.FILL);

        // 初始化X画笔 - 现代化设计
        xPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置X颜色为现代青绿色
        xPaint.setColor(Color.parseColor("#2C5F5D"));
        // 设置X字体大小，更大更清晰
        xPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 28, 
            getResources().getDisplayMetrics()));
        // 设置X对齐方式
        xPaint.setTextAlign(Paint.Align.CENTER);
        // 设置X样式
        xPaint.setStyle(Paint.Style.FILL);
        // 设置X粗体
        xPaint.setFakeBoldText(true);
        // 添加阴影效果
        xPaint.setShadowLayer(4f, 2f, 2f, Color.parseColor("#80000000"));

        // 初始化O画笔 - 现代化设计
        oPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置O颜色为现代珊瑚色
        oPaint.setColor(Color.parseColor("#FF6B6B"));
        // 设置O字体大小，更大更清晰
        oPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 28,
            getResources().getDisplayMetrics()));
        // 设置O对齐方式
        oPaint.setTextAlign(Paint.Align.CENTER);
        // 设置O样式
        oPaint.setStyle(Paint.Style.FILL);
        // 设置O粗体
        oPaint.setFakeBoldText(true);
        // 添加阴影效果
        oPaint.setShadowLayer(4f, 2f, 2f, Color.parseColor("#80000000"));

        // 初始化文本画笔 - 现代化设计
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置文本颜色为现代青绿色
        textPaint.setColor(Color.parseColor("#69B0AC"));
        // 设置文本字体大小，更清晰
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16,
            getResources().getDisplayMetrics()));
        // 设置文本对齐方式
        textPaint.setTextAlign(Paint.Align.CENTER);
        // 设置文本粗体
        textPaint.setFakeBoldText(true);
        // 设置文本字体
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        // 添加轻微阴影
        textPaint.setShadowLayer(2f, 1f, 1f, Color.parseColor("#40000000"));

        // 初始化标题画笔 - 现代化设计
        headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置标题颜色为现代青绿色背景
        headerPaint.setColor(Color.parseColor("#E0F2F1"));
        // 设置标题透明度
        headerPaint.setAlpha(120); // 适中的透明度
        // 设置标题样式
        headerPaint.setStyle(Paint.Style.FILL);

        // 初始化边框画笔 - 现代化设计
        borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置边框颜色为现代青绿色
        borderPaint.setColor(Color.parseColor("#B2DFDB"));
        // 设置边框样式
        borderPaint.setStyle(Paint.Style.STROKE);
        // 设置边框宽度，更细致
        borderPaint.setStrokeWidth(3f);
        // 设置线条连接样式
        borderPaint.setStrokeJoin(Paint.Join.ROUND);
        borderPaint.setStrokeCap(Paint.Cap.ROUND);

        // 初始化警告画笔 - 现代化设计
        warningPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置警告颜色为现代橙色
        warningPaint.setColor(Color.parseColor("#FFB74D"));
        // 设置警告样式
        warningPaint.setStyle(Paint.Style.STROKE);
        // 设置警告宽度，更现代
        warningPaint.setStrokeWidth(5f);
        // 设置线条样式
        warningPaint.setStrokeJoin(Paint.Join.ROUND);
        warningPaint.setStrokeCap(Paint.Cap.ROUND);

        // 初始化危险画笔 - 现代化设计
        dangerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置危险颜色为现代红色
        dangerPaint.setColor(Color.parseColor("#FF6B6B"));
        // 设置危险样式
        dangerPaint.setStyle(Paint.Style.STROKE);
        // 设置危险宽度，更现代
        dangerPaint.setStrokeWidth(5f);
        // 设置线条样式
        dangerPaint.setStrokeJoin(Paint.Join.ROUND);
        dangerPaint.setStrokeCap(Paint.Cap.ROUND);

        // 初始化成功画笔 - 现代化设计
        successPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置成功颜色为现代绿色
        successPaint.setColor(Color.parseColor("#81C784"));
        // 设置成功样式
        successPaint.setStyle(Paint.Style.STROKE);
        // 设置成功宽度，更现代
        successPaint.setStrokeWidth(5f);
        // 设置线条样式
        successPaint.setStrokeJoin(Paint.Join.ROUND);
        successPaint.setStrokeCap(Paint.Cap.ROUND);

        // 初始化提示发光画笔 - 现代化设计
        hintGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 设置提示发光样式
        hintGlowPaint.setStyle(Paint.Style.FILL);
        // 添加发光效果
        hintGlowPaint.setShadowLayer(8f, 0f, 0f, Color.parseColor("#4069B0AC"));

        // 初始化棋盘
        board = new Cell[boardSize][boardSize];
        // 初始化棋盘
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                board[i][j] = new Cell();
            }
        }

        // 初始化X计数
        rowXCount = new int[boardSize];
        // 初始化O计数
        rowOCount = new int[boardSize];
        // 初始化X计数
        colXCount = new int[boardSize];
        // 初始化O计数
        colOCount = new int[boardSize];

        // 设置视图可以接收点击事件
        setClickable(true);
        // 设置视图可以接收焦点
        setFocusable(true);

        // 初始化历史记录
        history = new ArrayList<>();
        // 初始化当前历史记录索引
        currentHistoryIndex = -1;
        // 初始化是否正在恢复状态
        isRestoringState = false;
    }

    // 测量视图大小
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // 获取宽度
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // 设置标题大小
        headerSize = width / 10f;
        // 设置单元格大小
        cellSize = (width - headerSize) / boardSize;
        // 设置高度
        int height = (int) (headerSize + cellSize * boardSize);
        // 设置视图大小
        setMeasuredDimension(width, height);
    }

    // 绘制视图
    @SuppressLint("DrawAllocation")
    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        // 绘制列标题
        for (int j = 0; j < boardSize; j++) {
            // 设置X
            float x = headerSize + j * cellSize;
            // 设置Y
            float y = 0;
            // 绘制标题
            drawHeader(canvas, x, y, colXCount[j], colOCount[j], true);
            
            // 检查列状态并绘制提示
            HeaderStatus colStatus = checkColumnStatus(j);
            // 如果列状态为成功，绘制成功背景
            if (colStatus == HeaderStatus.SUCCESS) {
                // 绘制成功背景
                canvas.drawRect(x + CELL_PADDING, CELL_PADDING,
                        x + cellSize - CELL_PADDING, headerSize - CELL_PADDING, successPaint);
            } else if (colStatus != HeaderStatus.NORMAL) {
                // 设置画笔
                Paint paint = colStatus == HeaderStatus.WARNING ? warningPaint : dangerPaint;
                // 绘制背景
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
            // 如果行状态为成功，绘制成功背景
            if (rowStatus == HeaderStatus.SUCCESS) {
                // 绘制成功背景
                canvas.drawRect(CELL_PADDING, y + CELL_PADDING,
                        headerSize - CELL_PADDING, y + cellSize - CELL_PADDING, successPaint);
            } else if (rowStatus != HeaderStatus.NORMAL) {
                // 设置画笔
                Paint paint = rowStatus == HeaderStatus.WARNING ? warningPaint : dangerPaint;
                // 绘制背景
                canvas.drawRect(CELL_PADDING, y + CELL_PADDING,
                        headerSize - CELL_PADDING, y + cellSize - CELL_PADDING, paint);
            }
        }

        // 绘制棋盘格子
        for (int i = 0; i < boardSize; i++) {
            // 绘制棋盘格子
            for (int j = 0; j < boardSize; j++) {
                // 设置左上角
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

    // 绘制标题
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
        
        // 设置文本对齐方式
        textPaint.setTextAlign(Paint.Align.CENTER);
        // 设置X
        float centerX = x + size / 2;
        // 绘制X
        canvas.drawText(xText, centerX, xTextY + textOffset, textPaint);
        // 绘制O
        canvas.drawText(oText, centerX, oTextY + textOffset, textPaint);
    }

    // 处理触摸事件
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) {
            return false; // 如果视图被禁用，不处理触摸事件
        }
        
        // 如果触摸事件为抬起，处理点击事件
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

    // 设置单元格值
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

        // 如果值不为空，更新计数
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
                if (currentHistoryIndex >= 0) {
                    BoardState lastState = history.get(currentHistoryIndex);
                    history.set(currentHistoryIndex, 
                        new BoardState(row, col, lastState.previousValue, value));
                }
            }
        }

        invalidate();
    }

    // 获取单元格值
    public String getCellValue(int row, int col) {
        return board[row][col].value;
    }

    // 设置初始格子
    public void setInitialCell(int row, int col, boolean isInitial) {
        board[row][col].isInitial = isInitial;
    }

    // 检查是否为初始格子
    public boolean isInitialCell(int row, int col) {
        return board[row][col].isInitial;
    }

    // 清除棋盘
    public void clearBoard() {
        // 检查是否有非初始格子需要清除
        boolean hasNonInitialValues = false;
        // 遍历棋盘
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

    // 重新计算计数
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

    // 设置单元格点击监听器
    public void setOnCellClickListener(OnCellClickListener listener) {
        this.listener = listener;
    }
    
    // 设置视图是否启用
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        // 可以在这里添加视觉反馈，比如改变透明度
        setAlpha(enabled ? 1.0f : 0.6f);
    }

    // 单元格点击监听器
    public interface OnCellClickListener {
        void onCellClick(int row, int col);
    }

    // 单元格类
    private static class Cell {
        String value;
        boolean isInitial;
    }

    // 检查行状态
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

    // 检查列状态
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

    // 检查三连警告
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

    // 检查行是否相同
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

    // 检查列是否相同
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

    // 显示提示效果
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
        
        // 添加更新监听器
        glowAnimator.addUpdateListener(animation -> {
            hintGlowRadius = (float) animation.getAnimatedValue();
            invalidate();
        });

        // 在动画结束时清除提示效果
        glowAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            // 在动画结束时清除提示效果
            public void onAnimationEnd(android.animation.Animator animation) {
                hintPosition[0] = -1;
                hintPosition[1] = -1;
                hintGlowRadius = 0;
                invalidate();
            }
        });

        // 开始动画
        glowAnimator.start();
        hintAnimator = glowAnimator;
    }

    // 检查是否可以撤销
    public boolean canUndo() {
        return currentHistoryIndex > 0 && !history.isEmpty();
    }

    // 检查是否可以重做
    public boolean canRedo() {
        return currentHistoryIndex < history.size() - 1 && !history.isEmpty();
    }

    // 撤销
    public void undo() {
        if (!canUndo()) return;
        
        // 尝试撤销
        try {
            // 获取当前历史记录
            BoardState state = history.get(currentHistoryIndex);
            if (state != null) {
                // 获取行和列
                int row = state.row;
                int col = state.col;
                
                // 如果行和列都为-1，则清除棋盘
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

                    // 更新最后修改的格子位置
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

    // 重做
    public void redo() {
        if (!canRedo()) return;
        
        // 尝试重做
        try {
            // 获取当前历史记录
            currentHistoryIndex++;
            BoardState state = history.get(currentHistoryIndex);
            // 如果历史记录不为空
            if (state != null) {
                // 获取行和列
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

    // 恢复状态
    private void restoreState(BoardState state) {
        if (state == null) return;

        // 尝试恢复状态
        try {
            // 获取行和列
            int row = state.row;
            int col = state.col;
            // 获取值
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

    // 标题状态
    private enum HeaderStatus {
        NORMAL,
        WARNING,
        ERROR,
        SUCCESS
    }

    // 棋盘状态
    private static class BoardState {
        final int row;
        final int col;
        final String previousValue;
        final String newValue;

        // 构造函数
        BoardState(int row, int col, String previousValue, String newValue) {
            this.row = row;
            this.col = col;
            this.previousValue = previousValue;
            this.newValue = newValue;
        }

        // 重写toString方法
        @NonNull
        @SuppressLint("DefaultLocale")
        @Override
        public String toString() {
            return String.format("BoardState[row=%d, col=%d, prev=%s, new=%s]", 
                row, col, previousValue, newValue);
        }
    }

    private boolean statesAreEqual(Cell[][] currentBoard, BoardState historyState) {
        // 由于现在只比较单个格子的变化，这个方法不再需要
        return false;
    }

    // 清除历史记录
    public void clearHistory() {
        history.clear();
        currentHistoryIndex = -1;
        isRestoringState = false;
        lastModifiedRow = -1;
        lastModifiedCol = -1;
    }

    // 设置棋盘大小
    public void setBoardSize(int size) {
        this.boardSize = size;
        board = new Cell[boardSize][boardSize];
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                board[i][j] = new Cell();
            }
        }

        // 设置新的计数
        rowXCount = new int[boardSize];
        rowOCount = new int[boardSize];
        colXCount = new int[boardSize];
        colOCount = new int[boardSize];

        // 清除历史记录
        history.clear();
        currentHistoryIndex = -1;
        isRestoringState = false;
        lastModifiedRow = -1;
        lastModifiedCol = -1;

        requestLayout();
        invalidate();
    }
    
    // 添加 setBoard 方法用于设置棋盘状态
    public void setBoard(int[][] boardData) {
        if (boardData == null || boardData.length != boardSize || boardData[0].length != boardSize) {
            return;
        }
        
        // 清除当前棋盘
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                board[i][j].value = null;
                board[i][j].isInitial = false;
            }
        }
        
        // 设置新的棋盘状态
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (boardData[i][j] == 1) {
                    board[i][j].value = "X";
                } else if (boardData[i][j] == 2) {
                    board[i][j].value = "O";
                }
            }
        }
        
        // 重新计算计数
        recalculateCounts();
        
        // 清除历史记录
        history.clear();
        currentHistoryIndex = -1;
        isRestoringState = false;
        lastModifiedRow = -1;
        lastModifiedCol = -1;
        
        invalidate();
    }
} 