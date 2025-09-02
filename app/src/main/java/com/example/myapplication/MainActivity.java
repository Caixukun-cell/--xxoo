package com.example.myapplication;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class MainActivity extends AppCompatActivity implements GameBoardView.OnCellClickListener {
    private int boardSize;
    private static final int MAX_HINTS = 30;

    private GameBoardView gameBoard;
    private TextView messageText;
    private String[][] solution;
    private int hintsUsed;
    private MaterialCardView gameBoardCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 获取选择的棋盘大小
        boardSize = getIntent().getIntExtra(StartActivity.EXTRA_BOARD_SIZE, 8);
        
        // 设置语言环境
        Resources resources = getResources();
        Configuration config = resources.getConfiguration();
        config.setLocale(Locale.SIMPLIFIED_CHINESE);
        resources.updateConfiguration(config, resources.getDisplayMetrics());
        
        setContentView(R.layout.activity_main);

        gameBoard = findViewById(R.id.gameBoard);
        gameBoard.setBoardSize(boardSize); // 设置棋盘大小
        
        messageText = findViewById(R.id.messageText);
        gameBoardCard = findViewById(R.id.gameBoardCard);
        
        Button newGameButton = findViewById(R.id.newGameButton);
        Button clearButton = findViewById(R.id.clearButton);
        Button checkButton = findViewById(R.id.checkButton);
        Button hintButton = findViewById(R.id.hintButton);
        MaterialButton undoButton = findViewById(R.id.undoButton);
        MaterialButton redoButton = findViewById(R.id.redoButton);

        gameBoard.setOnCellClickListener(this);

        newGameButton.setOnClickListener(v -> {
            animateButton(v);
            initGame();
        });
        
        clearButton.setOnClickListener(v -> {
            animateButton(v);
            clearBoard();
        });
        
        checkButton.setOnClickListener(v -> {
            animateButton(v);
            checkSolution();
        });
        
        hintButton.setOnClickListener(v -> {
            animateButton(v);
            showHint();
        });
        
        undoButton.setOnClickListener(v -> {
            if (gameBoard.canUndo()) {
                animateButton(v);
                gameBoard.undo();
                updateUndoRedoButtons(undoButton, redoButton);
            }
        });
        
        redoButton.setOnClickListener(v -> {
            if (gameBoard.canRedo()) {
                animateButton(v);
                gameBoard.redo();
                updateUndoRedoButtons(undoButton, redoButton);
            }
        });

        // 初始化按钮状态
        updateUndoRedoButtons(undoButton, redoButton);

        // 添加入场动画
        animateEntrance();
        
        initGame();
    }

    private void animateEntrance() {
        // 获取所有需要动画的视图
        List<View> animatedViews = new ArrayList<>();
        animatedViews.add(findViewById(R.id.titleCard));
        animatedViews.add(findViewById(R.id.buttonsCard));
        animatedViews.add(gameBoardCard);
        animatedViews.add(findViewById(R.id.controlsCard));

        // 设置初始状态
        for (View view : animatedViews) {
            view.setAlpha(0f);
            view.setTranslationY(100f);
        }

        // 创建动画集合
        AnimatorSet animatorSet = new AnimatorSet();
        List<ObjectAnimator> animators = new ArrayList<>();

        // 为每个视图创建动画
        for (int i = 0; i < animatedViews.size(); i++) {
            View view = animatedViews.get(i);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(view, "alpha", 0f, 1f);
            ObjectAnimator translationY = ObjectAnimator.ofFloat(view, "translationY", 100f, 0f);
            
            alpha.setDuration(500);
            translationY.setDuration(500);
            
            alpha.setStartDelay(i * 100);
            translationY.setStartDelay(i * 100);
            
            animators.add(alpha);
            animators.add(translationY);
        }

        animatorSet.playTogether(animators.toArray(new ObjectAnimator[0]));
        animatorSet.setInterpolator(new OvershootInterpolator(0.8f));
        animatorSet.start();
    }

    private void animateButton(View view) {
        view.animate()
            .scaleX(0.9f)
            .scaleY(0.9f)
            .setDuration(100)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .withEndAction(() -> {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
            })
            .start();
    }

    private void updateUndoRedoButtons(MaterialButton undoButton, MaterialButton redoButton) {
        undoButton.setEnabled(gameBoard.canUndo());
        redoButton.setEnabled(gameBoard.canRedo());
    }

    private void initGame() {
        // 生成解决方案
        solution = null;
        int maxAttempts = 10;
        int attempts = 0;
        
        while (solution == null && attempts < maxAttempts) {
            try {
                solution = generateSolution();
                attempts++;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        if (solution == null) {
            Toast.makeText(this, "生成解决方案失败，请重试", Toast.LENGTH_SHORT).show();
            return;
        }
        
        hintsUsed = 0;

        // 清除棋盘上的所有标记
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                gameBoard.setInitialCell(i, j, false);
                gameBoard.setCellValue(i, j, null);
            }
        }

        // 随机放置初始标记
        Random random = new Random();
        
        // 随机放置行初始标记
        for (int row = 0; row < boardSize; row++) {
            int col = random.nextInt(boardSize);
            gameBoard.setInitialCell(row, col, true);
            gameBoard.setCellValue(row, col, solution[row][col]);
        }

        // 随机放置列初始标记
        for (int col = 0; col < boardSize; col++) {
            boolean hasInitial = false;
            for (int row = 0; row < boardSize; row++) {
                if (gameBoard.isInitialCell(row, col)) {
                    hasInitial = true;
                    break;
                }
            }
            if (!hasInitial) {
                int row;
                do {
                    row = random.nextInt(boardSize);
                } while (gameBoard.isInitialCell(row, col));
                gameBoard.setInitialCell(row, col, true);
                gameBoard.setCellValue(row, col, solution[row][col]);
            }
        }

        // 目标初始标记数量
        int targetInitialCells = (int) (boardSize * boardSize * 0.3); // 30%的棋盘
        int currentInitialCells = 0;
        
        // 计算当前初始标记数量
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard.isInitialCell(i, j)) {
                    currentInitialCells++;
                }
            }
        }

        // 计算可用单元格
        List<Point> availableCells = new ArrayList<>();
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (!gameBoard.isInitialCell(i, j)) {
                    availableCells.add(new Point(i, j));
                }
            }
        }

        // 填充初始标记
        while (currentInitialCells < targetInitialCells && !availableCells.isEmpty()) {
            int index = random.nextInt(availableCells.size());
            Point point = availableCells.remove(index);
            
            // 检查是否需要填充
            int rowCount = 0, colCount = 0;
            for (int k = 0; k < boardSize; k++) {
                if (gameBoard.isInitialCell(point.x, k)) rowCount++;
                if (gameBoard.isInitialCell(k, point.y)) colCount++;
            }
            
            // 如果行或列的初始标记数量小于4，则填充
            if (rowCount < 4 && colCount < 4) {
                gameBoard.setInitialCell(point.x, point.y, true);
                gameBoard.setCellValue(point.x, point.y, solution[point.x][point.y]);
                currentInitialCells++;
            }
        }

        // 清除历史记录
        gameBoard.clearHistory();
        messageText.setVisibility(View.GONE);
        
        // 更新按钮状态
        updateUndoRedoButtons(
            findViewById(R.id.undoButton),
            findViewById(R.id.redoButton)
        );
    }

    private String[][] generateSolution() {
        String[][] board = new String[boardSize][boardSize];
        if (solve(board, 0, 0)) {
            return board;
        }
        return null;
    }

    private boolean solve(String[][] board, int row, int col) {
        if (col == boardSize) {
            row++;
            col = 0;
        }
        if (row == boardSize) {
            return true;
        }

        String[] values = {"X", "O"};
        Random random = new Random();
        if (random.nextBoolean()) {
            String temp = values[0];
            values[0] = values[1];
            values[1] = temp;
        }

        for (String value : values) {
            if (isValidMove(board, row, col, value)) {
                board[row][col] = value;
                if (solve(board, row, col + 1)) {
                    return true;
                }
                board[row][col] = null;
            }
        }

        return false;
    }

    private boolean isValidMove(String[][] board, int row, int col, String value) {
        // 检查水平方向上的连续标记
        if (col >= 2 &&
            value.equals(board[row][col-1]) &&
            value.equals(board[row][col-2])) {
            return false;
        }

        // 检查垂直方向上的连续标记
        if (row >= 2 &&
            value.equals(board[row-1][col]) &&
            value.equals(board[row-2][col])) {
            return false;
        }

        // 检查水平方向上的标记数量
        int rowX = 0, rowO = 0;
        for (int j = 0; j < boardSize; j++) {
            if (board[row][j] != null) {
                if (board[row][j].equals("X")) rowX++;
                else rowO++;
            }
        }
        if (value.equals("X") && rowX >= boardSize/2) return false;
        if (value.equals("O") && rowO >= boardSize/2) return false;

        // 检查垂直方向上的标记数量
        int colX = 0, colO = 0;
        for (int i = 0; i < boardSize; i++) {
            if (board[i][col] != null) {
                if (board[i][col].equals("X")) colX++;
                else colO++;
            }
        }
        if (value.equals("X") && colX >= boardSize/2) return false;
        if (value.equals("O") && colO >= boardSize/2) return false;

        return true;
    }

    @Override
    public void onCellClick(int row, int col) {
        if (gameBoard.isInitialCell(row, col)) {
            return;
        }

        String currentValue = gameBoard.getCellValue(row, col);
        String newValue;
        if (currentValue == null) {
            newValue = "X";
        } else if (currentValue.equals("X")) {
            newValue = "O";
        } else {
            newValue = null;
        }
        
        gameBoard.setCellValue(row, col, newValue);
        
        // 更新按钮状态
        updateUndoRedoButtons(
            findViewById(R.id.undoButton),
            findViewById(R.id.redoButton)
        );
    }

    private void clearBoard() {
        gameBoard.clearBoard();
        messageText.setVisibility(View.GONE);
        
        // 更新按钮状态
        updateUndoRedoButtons(
            findViewById(R.id.undoButton),
            findViewById(R.id.redoButton)
        );
    }

    private void checkSolution() {
        // 检查所有单元格是否都被填充
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard.getCellValue(i, j) == null) {
                    showMessage(getString(R.string.message_fill_all));
                    return;
                }
            }
        }

        if (checkRows() && checkColumns() && checkNoTriples()) {
            showMessage(getString(R.string.message_success));
        } else {
            showMessage(getString(R.string.message_incorrect));
        }
    }

    private boolean checkRows() {
        for (int i = 0; i < boardSize; i++) {
            int xCount = 0;
            String[] row = new String[boardSize];
            for (int j = 0; j < boardSize; j++) {
                row[j] = gameBoard.getCellValue(i, j);
                if (row[j].equals("X")) xCount++;
            }
            if (xCount != boardSize/2) return false;

            // 检查是否有重复的行
            for (int k = 0; k < i; k++) {
                boolean same = true;
                for (int j = 0; j < boardSize; j++) {
                    if (!row[j].equals(gameBoard.getCellValue(k, j))) {
                        same = false;
                        break;
                    }
                }
                if (same) return false;
            }
        }
        return true;
    }

    private boolean checkColumns() {
        for (int j = 0; j < boardSize; j++) {
            int xCount = 0;
            String[] col = new String[boardSize];
            for (int i = 0; i < boardSize; i++) {
                col[i] = gameBoard.getCellValue(i, j);
                if (col[i].equals("X")) xCount++;
            }
            if (xCount != boardSize/2) return false;

            // 检查是否有重复的列
            for (int k = 0; k < j; k++) {
                boolean same = true;
                for (int i = 0; i < boardSize; i++) {
                    if (!col[i].equals(gameBoard.getCellValue(i, k))) {
                        same = false;
                        break;
                    }
                }
                if (same) return false;
            }
        }
        return true;
    }

    private boolean checkNoTriples() {
        // 检查水平方向上的连续标记
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize - 2; j++) {
                String v1 = gameBoard.getCellValue(i, j);
                String v2 = gameBoard.getCellValue(i, j+1);
                String v3 = gameBoard.getCellValue(i, j+2);
                if (v1.equals(v2) && v2.equals(v3)) {
                    return false;
                }
            }
        }

        // 检查垂直方向上的连续标记
        for (int j = 0; j < boardSize; j++) {
            for (int i = 0; i < boardSize - 2; i++) {
                String v1 = gameBoard.getCellValue(i, j);
                String v2 = gameBoard.getCellValue(i+1, j);
                String v3 = gameBoard.getCellValue(i+2, j);
                if (v1.equals(v2) && v2.equals(v3)) {
                    return false;
                }
            }
        }

        return true;
    }

    private void showHint() {
        if (hintsUsed >= MAX_HINTS) {
            showMessage(getString(R.string.message_hint_max));
            return;
        }

        // 获取所有空单元格
        List<Point> emptyCells = new ArrayList<>();
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (gameBoard.getCellValue(i, j) == null) {
                    emptyCells.add(new Point(i, j));
                }
            }
        }

        if (emptyCells.isEmpty()) {
            showMessage(getString(R.string.message_all_filled));
            return;
        }

        Random random = new Random();
        Point point = emptyCells.get(random.nextInt(emptyCells.size()));
        gameBoard.setCellValue(point.x, point.y, solution[point.x][point.y]);
        gameBoard.showHintEffect(point.x, point.y);
        hintsUsed++;

        showMessage(getString(R.string.message_hint_used, hintsUsed, point.x + 1, point.y + 1,
                solution[point.x][point.y]));
    }

    private void showMessage(String message) {
        if (messageText.getVisibility() == View.GONE) {
            messageText.setAlpha(0f);
            messageText.setVisibility(View.VISIBLE);
            messageText.animate()
                .alpha(1f)
                .setDuration(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        }
        messageText.setText(message);
    }

    private static class Point {
        int x, y;
        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
}