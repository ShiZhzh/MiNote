/*
 * 版权信息
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * 使用Apache License 2.0开源协议
 */

// 声明包名：所有UI相关的类都在这个包下
package net.micode.notes.ui;

// ==================== Android系统类导入 ====================

// Android内置的菜单资源（这里其实没用到，因为后面用的是自定义菜单）
// Activity是Android四大组件之一，是所有界面的基类
import android.annotation.SuppressLint;
import android.app.Activity;
// 对话框，用于显示提示、确认等信息
import android.app.AlertDialog;
// 对话框基类
import android.app.Dialog;
// 桌面小部件管理器，用于更新便签小部件
import android.appwidget.AppWidgetManager;
// 异步查询处理器，用于在后台线程查询数据库，不阻塞界面
import android.content.AsyncQueryHandler;
// 内容解析器，用于操作数据库（增删改查）
import android.content.ContentResolver;
// 用于存储一组键值对，操作数据库时使用
import android.content.ContentValues;
// 上下文，提供应用环境信息
import android.content.Context;
// 对话框点击监听器
import android.content.DialogInterface;
// Intent用于在不同组件之间传递消息（跳转页面、发送广播等）
import android.content.Intent;
// 轻量级数据存储（键值对），用于保存用户偏好设置
import android.content.SharedPreferences;
// 数据库游标，用于遍历查询结果
import android.database.Cursor;
// 后台异步任务，用于执行耗时操作
import android.os.AsyncTask;
// 保存和恢复界面状态
import android.os.Bundle;
// 偏好设置管理器
import android.preference.PreferenceManager;
// 文本可编辑接口
import android.text.Editable;
// 文本工具类，判断字符串是否为空等
import android.text.TextUtils;
// 文本变化监听器
import android.text.TextWatcher;
// 日志工具，用于打印调试信息
import android.util.Log;
// 操作模式（ActionMode），用于多选时的顶部操作栏
import android.view.ActionMode;
// 上下文菜单（长按菜单）
import android.view.ContextMenu;
// 上下文菜单信息
import android.view.ContextMenu.ContextMenuInfo;
// 菜单类
import android.view.Menu;
// 菜单项类
import android.view.MenuInflater;
import android.view.MenuItem;
// 菜单项点击监听器
import android.view.MenuItem.OnMenuItemClickListener;
// 屏幕显示信息
import android.view.Display;
// 触觉反馈常量（长按时的震动）
import android.view.HapticFeedbackConstants;
// 布局加载器，用于将XML布局转换为View对象
import android.view.LayoutInflater;
// 触摸事件
import android.view.MotionEvent;
// 视图基类
import android.view.View;
// 点击监听器
import android.view.View.OnClickListener;
// 上下文菜单创建监听器
import android.view.View.OnCreateContextMenuListener;
// 触摸监听器
import android.view.ViewGroup;
import android.view.View.OnTouchListener;
// 输入法管理器，用于控制软键盘
import android.view.inputmethod.InputMethodManager;
// 适配器视图点击监听器
import android.widget.AdapterView;
// 列表项点击监听器
import android.widget.AdapterView.OnItemClickListener;
// 列表项长按监听器
import android.widget.AdapterView.OnItemLongClickListener;
// 按钮控件
import android.widget.Button;
// 文本编辑框
import android.widget.EditText;
// 列表视图（核心控件，显示便签列表）
import android.widget.ListView;
// 弹出菜单（Android 3.0+）
import android.widget.PopupMenu;
// 文本显示控件
import android.widget.TextView;
// 吐司提示（屏幕底部弹出的简短消息）
import android.widget.Toast;

// ==================== 项目内部类导入 ====================

// R文件，包含所有资源的引用（布局、图片、字符串等）
        import androidx.annotation.NonNull;

        import net.micode.notes.R;
// 数据模型类，定义数据库表结构和常量
import net.micode.notes.data.Notes;
// 便签表的列定义
import net.micode.notes.data.Notes.NoteColumns;
// Google任务同步服务
import net.micode.notes.gtask.remote.GTaskSyncService;
// 工作中的便签（编辑中的便签）
import net.micode.notes.model.WorkingNote;
// 备份工具类
import net.micode.notes.tool.BackupUtils;
// 数据工具类，封装数据库操作
import net.micode.notes.tool.DataUtils;
// 资源解析器，解析颜色、背景等资源
import net.micode.notes.tool.ResourceParser;
// 列表适配器，连接数据和ListView
import net.micode.notes.ui.NotesListAdapter.AppWidgetAttribute;
// 2x尺寸桌面小部件
import net.micode.notes.widget.NoteWidgetProvider_2x;
// 4x尺寸桌面小部件
import net.micode.notes.widget.NoteWidgetProvider_4x;

// ==================== Java标准类导入 ====================

// 缓冲字符读取流
import java.io.BufferedReader;
// IO异常
import java.io.IOException;
// 输入流
import java.io.InputStream;
// 输入流读取器
import java.io.InputStreamReader;
// HashSet集合，用于存储不重复的元素
import java.util.HashSet;
// 弱引用，用于避免内存泄漏
import java.lang.ref.WeakReference;

/**
 * 便签列表活动 - 应用的主界面
 *
 * 核心职责：
 * 1. 显示便签和文件夹列表（支持根目录、子文件夹、通话记录三种状态）
 * 2. 处理用户交互（点击、长按、菜单操作）
 * 3. 管理便签的增删改查操作
 * 4. 支持批量操作（多选、批量删除、批量移动）
 * 5. 与Google Tasks同步
 * 6. 管理桌面小部件更新
 *
 * 实现接口：
 * - OnClickListener：处理按钮点击事件
 * - OnItemLongClickListener：处理列表项长按事件（进入多选模式）
 */
public class NotesListActivity extends Activity implements OnClickListener, OnItemLongClickListener {

    // ==================== 常量定义 ====================

    /**
     * 查询令牌：查询便签列表
     * 用于标识异步查询的类型，在回调中区分不同查询
     */
    private static final int FOLDER_NOTE_LIST_QUERY_TOKEN = 0;

    /**
     * 查询令牌：查询文件夹列表
     * 用于移动便签时选择目标文件夹
     */
    private static final int FOLDER_LIST_QUERY_TOKEN      = 1;

    /**
     * 菜单项ID：删除文件夹
     */
    private static final int MENU_FOLDER_DELETE = 0;

    /**
     * 菜单项ID：查看文件夹
     */
    private static final int MENU_FOLDER_VIEW = 1;

    /**
     * 菜单项ID：修改文件夹名称
     */
    private static final int MENU_FOLDER_CHANGE_NAME = 2;

    /**
     * SharedPreferences键名：是否已添加欢迎便签
     * 用于标记是否是首次使用应用
     */
    private static final String PREFERENCE_ADD_INTRODUCTION = "net.micode.notes.introduction";

    /**
     * 列表编辑状态枚举
     * 定义了三种界面状态，控制界面显示和交互行为
     *
     * NOTE_LIST：根目录状态
     *   - 显示所有便签和文件夹
     *   - 显示"新建便签"和"设置"按钮
     *   - 隐藏标题栏
     *
     * SUB_FOLDER：子文件夹状态
     *   - 显示某个文件夹内的便签
     *   - 显示标题栏（显示文件夹名称）
     *   - 支持返回上级
     *
     * CALL_RECORD_FOLDER：通话记录文件夹状态
     *   - 系统特殊文件夹，显示通话记录
     *   - 隐藏"新建便签"和"设置"按钮
     *   - 不支持新建便签
     */
    private enum ListEditState {
        NOTE_LIST,           // 根目录状态
        SUB_FOLDER,          // 子文件夹状态
        CALL_RECORD_FOLDER   // 通话记录文件夹状态
    };

    // ==================== 成员变量 ====================

    /** 当前列表状态，控制界面显示逻辑（根目录/子文件夹/通话记录） */
    private ListEditState mState;

    /** 后台查询处理器，用于异步查询数据库（避免阻塞主线程） */
    private BackgroundQueryHandler mBackgroundQueryHandler;

    /** 便签列表适配器，连接数据和ListView，负责将数据转换为列表项视图 */
    private NotesListAdapter mNotesListAdapter;

    /** 便签列表视图，核心界面组件，显示便签和文件夹列表 */
    private ListView mNotesListView;

    /** "新建便签"按钮，用于创建新的便签 */
    private Button mAddNewNote;

    /** "设置"按钮（右上角菜单按钮），用于打开菜单 */
    private Button mMenuSet;

    /**
     * 触摸事件分发标志
     * 用于处理"新建便签"按钮透明区域的触摸穿透
     * 当用户点击按钮的透明区域时，事件应该传递给后面的ListView
     */
    private boolean mDispatch;

    /** 触摸起始Y坐标，用于计算触摸移动距离 */
    private int mOriginY;

    /** 触摸分发Y坐标，用于重新计算事件坐标后分发给ListView */
    private int mDispatchY;

    /** 标题栏文本，显示当前文件夹名称（子文件夹时显示） */
    private TextView mTitleBar;

    /** 当前文件夹ID，标识用户所在位置（根目录ID或子文件夹ID） */
    private long mCurrentFolderId;

    /** 内容解析器，操作数据库的入口，用于增删改查便签数据 */
    private ContentResolver mContentResolver;

    /** 多选模式回调，处理批量操作（删除、移动等） */
    private ModeCallback mModeCallBack;

    /** 日志标签，用于过滤日志输出 */
    private static final String TAG = "NotesListActivity";

    /** 列表滚动速率，用于自动滚动（单位：像素/毫秒） */
    public static final int NOTES_LISTVIEW_SCROLL_RATE = 30;

    /**
     * 当前长按选中的便签数据
     * 用于上下文菜单操作（文件夹的查看、删除、改名）
     */
    private NoteItemData mFocusNoteDataItem;

    // ==================== SQL查询条件 ====================

    /**
     * 普通查询条件：查询指定父文件夹下的所有内容
     * SQL: PARENT_ID = ?
     * 用途：在子文件夹内查询该文件夹的所有便签
     * 参数：父文件夹ID
     */
    private static final String NORMAL_SELECTION = NoteColumns.PARENT_ID + "=?";

    /**
     * 根文件夹查询条件：复杂的复合条件
     * SQL: (TYPE <> SYSTEM AND PARENT_ID = ?) OR (ID = CALL_RECORD_FOLDER AND NOTES_COUNT > 0)
     *
     * 逻辑说明：
     * 1. 第一部分：查询非系统类型的、父ID为指定值的记录
     *    - 这包括普通便签和用户创建的文件夹
     *    - 排除系统类型的特殊项
     *
     * 2. 第二部分：查询通话记录文件夹（如果有通话记录）
     *    - 通话记录是系统特殊文件夹
     *    - 只有当有通话记录时才显示（NOTES_COUNT > 0）
     *
     * 用途：主界面显示，需要同时显示普通项和通话记录文件夹
     */
    private static final String ROOT_FOLDER_SELECTION = "(" + NoteColumns.TYPE + "<>"
            + Notes.TYPE_SYSTEM + " AND " + NoteColumns.PARENT_ID + "=?)" + " OR ("
            + NoteColumns.ID + "=" + Notes.ID_CALL_RECORD_FOLDER + " AND "
            + NoteColumns.NOTES_COUNT + ">0)";

    // ==================== 请求码 ====================

    /** 请求码：打开已有便签 */
    private final static int REQUEST_CODE_OPEN_NODE = 102;

    /** 请求码：新建便签 */
    private final static int REQUEST_CODE_NEW_NODE  = 103;

    // ==================== Activity生命周期方法 ====================

    /**
     * Activity创建时调用（每个Activity只创建一次）
     * 这是生命周期的起点，用于初始化界面和基础数据
     *
     * @param savedInstanceState 保存的状态数据，用于恢复界面
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 调用父类方法，必须首先执行
        super.onCreate(savedInstanceState);

        // 设置界面布局：加载res/layout/note_list.xml文件
        // 这是界面的视觉结构定义
        setContentView(R.layout.note_list);

        // 初始化所有资源（控件、监听器等）
        initResources();

        setAppInfoFromRawRes();
    }

    /**
     * 子Activity返回结果时调用
     * 例如：从编辑页面返回时刷新列表
     *
     * @param requestCode 启动时传入的请求码，用于识别是哪个请求
     * @param resultCode  返回的结果码（RESULT_OK表示成功）
     * @param data        返回的数据
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        // 判断是否是打开或新建便签的返回，且操作成功
        if (resultCode == RESULT_OK
                && (requestCode == REQUEST_CODE_OPEN_NODE || requestCode == REQUEST_CODE_NEW_NODE)) {
            // 清空适配器数据，强制刷新
            // 实际刷新在onStart中执行
            mNotesListAdapter.changeCursor(null);
        } else {
            // 其他情况调用父类处理
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    /**
     * 首次使用引导方法
     * 从raw资源目录读取introduction文件，创建欢迎便签
     * 使用SharedPreferences记录是否已执行过
     */
    private void setAppInfoFromRawRes() {
        // 获取默认的SharedPreferences实例
        // 用于存储简单的键值对数据
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);

        // 检查是否已添加过欢迎便签
        // 如果没有（false），则执行添加逻辑
        if (!sp.getBoolean(PREFERENCE_ADD_INTRODUCTION, false)) {

            // StringBuilder用于高效拼接字符串
            StringBuilder sb = new StringBuilder();
            InputStream in = null;  // 输入流，用于读取文件

            try {
                // 打开raw资源目录下的introduction文件
                // R.raw.introduction是资源的唯一标识
                in = getResources().openRawResource(R.raw.introduction);

                if (in != null) {
                    // 将字节流转换为字符流，使用默认编码
                    InputStreamReader isr = new InputStreamReader(in);
                    // 使用缓冲读取器提高效率
                    BufferedReader br = new BufferedReader(isr);

                    // 字符缓冲区，每次读取1024个字符
                    char [] buf = new char[1024];
                    int len = 0;  // 实际读取的字符数

                    // 循环读取文件内容，直到文件末尾（返回-1）
                    while ((len = br.read(buf)) > 0) {
                        // 将读取的字符追加到StringBuilder
                        sb.append(buf, 0, len);
                    }
                } else {
                    // 文件打开失败，记录错误日志
                    Log.e(TAG, "Read introduction file error");
                    return;  // 退出方法
                }
            } catch (IOException e) {
                // 捕获IO异常（文件不存在、读取错误等）
                e.printStackTrace();  // 打印异常堆栈
                return;
            } finally {
                // finally块：无论是否发生异常都会执行
                // 用于关闭资源，防止内存泄漏
                if(in != null) {
                    try {
                        in.close();  // 关闭输入流
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }

            WorkingNote note = WorkingNote.createEmptyNote(this, Notes.ID_ROOT_FOLDER,
                    AppWidgetManager.INVALID_APPWIDGET_ID, Notes.TYPE_WIDGET_INVALIDE,
                    ResourceParser.RED);

            // 设置便签文本内容（从文件读取的内容）
            note.setWorkingText(sb.toString());

            // 保存便签到数据库
            if (note.saveNote()) {
                // 保存成功，记录已添加标志
                // edit()获取编辑器，putBoolean设置值，commit()提交保存
                sp.edit().putBoolean(PREFERENCE_ADD_INTRODUCTION, true).commit();
            } else {
                // 保存失败，记录错误
                Log.e(TAG, "Save introduction note error");
                return;
            }
        }
    }

    /**
     * Activity变为可见时调用
     * 在onCreate之后，或从其他页面返回时调用
     * 用于刷新数据
     */
    @Override
    protected void onStart() {
        super.onStart();
        // 启动异步查询，刷新便签列表
        startAsyncNotesListQuery();
    }

    /**
     * 初始化所有资源
     * 这是核心的初始化方法，设置所有控件和监听器
     */
    @SuppressLint("ClickableViewAccessibility")
    private void initResources() {
        // 获取内容解析器，这是操作数据库的入口
        mContentResolver = this.getContentResolver();

        // 创建后台查询处理器，传入内容解析器
        // 用于在后台线程执行数据库查询，避免阻塞主线程
        mBackgroundQueryHandler = new BackgroundQueryHandler(this.getContentResolver());

        // 默认当前文件夹为根目录
        mCurrentFolderId = Notes.ID_ROOT_FOLDER;

        // ==================== 初始化ListView ====================

        // 通过findViewById获取布局中的ListView控件
        // R.id.notes_list是在XML中定义的ID
        mNotesListView = (ListView) findViewById(R.id.notes_list);

        // 为ListView添加底部视图（Footer）
        // 这里加载的是note_list_footer布局，可能是空白区域或加载提示
        // 第三个参数false表示不可点击
        mNotesListView.addFooterView(
                LayoutInflater.from(this).inflate(R.layout.note_list_footer, null),
                null, false
        );

        // 设置列表项点击监听器
        mNotesListView.setOnItemClickListener(new OnListItemClickListener());

        // 设置列表项长按监听器（当前Activity实现了该接口）
        mNotesListView.setOnItemLongClickListener(this);

        // 创建适配器，负责将数据转换为列表项视图
        mNotesListAdapter = new NotesListAdapter(this);

        // 将适配器绑定到ListView
        mNotesListView.setAdapter(mNotesListAdapter);

        // ==================== 初始化按钮 ====================

        // 初始化"新建便签"按钮
        mAddNewNote = (Button) findViewById(R.id.btn_new_note);
        // 设置点击监听器（当前Activity实现OnClickListener）
        mAddNewNote.setOnClickListener(this);
        // 设置触摸监听器，处理特殊交互（透明区域穿透）
        mAddNewNote.setOnTouchListener(new NewNoteOnTouchListener());

        // 在 NotesListActivity.java 的 initResources() 方法中
        mMenuSet = (Button) findViewById(R.id.btn_set);

        mMenuSet.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                Log.d(TAG, "MenuSet clicked");

                // 使用 PopupMenu 替代 openOptionsMenu，绕过所有系统焦点问题
                PopupMenu popup = new PopupMenu(NotesListActivity.this, mMenuSet);
                MenuInflater inflater = popup.getMenuInflater();

                // 根据当前状态加载不同菜单
                switch (mState) {
                    case NOTE_LIST:
                        inflater.inflate(R.menu.note_list, popup.getMenu());
                        MenuItem syncItem = popup.getMenu().findItem(R.id.menu_sync);
                        if (syncItem != null) {
                            syncItem.setTitle(GTaskSyncService.isSyncing() ?
                                    R.string.menu_sync_cancel : R.string.menu_sync);
                        }
                        break;
                    case SUB_FOLDER:
                        inflater.inflate(R.menu.sub_folder, popup.getMenu());
                        break;
                    case CALL_RECORD_FOLDER:
                        inflater.inflate(R.menu.call_record_folder, popup.getMenu());
                        break;
                }

                popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override
                    public boolean onMenuItemClick(MenuItem item) {
                        return onOptionsItemSelected(item);
                    }
                });

                popup.show();
            }
        });

        // ==================== 初始化状态变量 ====================

        // 触摸分发标志，初始为false
        mDispatch = false;
        mDispatchY = 0;  // 分发Y坐标
        mOriginY = 0;    // 原始Y坐标

        // 初始化标题栏
        mTitleBar = (TextView) findViewById(R.id.tv_title_bar);

        // 初始状态：根目录便签列表
        mState = ListEditState.NOTE_LIST;

        // 创建多选模式回调对象
        mModeCallBack = new ModeCallback();
    }

    // ==================== 内部类：多选模式回调 ====================

    /**
     * 多选模式回调类
     *
     * 职责：
     * 1. 管理多选模式的生命周期（创建、准备、销毁）
     * 2. 处理菜单项点击事件（删除、移动）
     * 3. 管理列表项的选中状态
     * 4. 更新操作栏UI（标题、菜单项状态）
     *
     * 实现接口：
     * - MultiChoiceModeListener：多选模式生命周期和状态监听
     * - OnMenuItemClickListener：菜单项点击监听
     *
     * 触发条件：
     * - 用户长按便签（非文件夹）时进入多选模式
     * - 此时会显示操作栏，包含删除、移动等操作
     */
    private class ModeCallback implements
            ListView.MultiChoiceModeListener,
            OnMenuItemClickListener {

        /** 下拉菜单（全选/取消全选） */
        private DropdownMenu mDropDownMenu;

        /** 操作模式实例，用于控制操作栏 */
        private ActionMode mActionMode;

        /** 菜单对象 */
        private Menu menu;

        /**
         * 创建操作模式时调用
         * 这是多选模式的入口，初始化操作栏UI和所有监听器
         *
         * 执行流程：
         * 1. 加载菜单布局（删除、移动等操作按钮）
         * 2. 根据当前状态决定是否显示"移动"按钮
         * 3. 设置适配器为多选模式（显示复选框）
         * 4. 隐藏新建和设置按钮
         * 5. 创建下拉菜单（全选/取消全选）
         *
         * @param mode 操作模式实例
         * @param menu 操作栏菜单
         * @return true表示成功创建
         */
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            // 加载菜单布局文件（res/menu/note_list_options.xml）
            // 包含删除、移动等操作按钮
            getMenuInflater().inflate(R.menu.note_list_options, menu);

            // 保存菜单引用，供后续使用
            this.menu = menu;

            // 设置删除按钮的点击监听器
            menu.findItem(R.id.delete).setOnMenuItemClickListener(this);

            // 获取"移动"菜单项
            MenuItem mMoveMenu = menu.findItem(R.id.move);

            // 判断是否应该显示"移动"按钮
            // 条件：不在通话记录文件夹 且 存在用户创建的文件夹
            if (mFocusNoteDataItem.getParentId() == Notes.ID_CALL_RECORD_FOLDER
                    || DataUtils.getUserFolderCount(mContentResolver) == 0) {
                mMoveMenu.setVisible(false);  // 隐藏移动按钮
            } else {
                mMoveMenu.setVisible(true);   // 显示移动按钮
                mMoveMenu.setOnMenuItemClickListener(this);  // 设置监听
            }

            // 保存操作模式引用
            mActionMode = mode;

            // 设置适配器为多选模式（显示复选框）
            mNotesListAdapter.setChoiceMode(true);

            // 禁用长按（多选模式下不需要再响应长按）
            mNotesListView.setLongClickable(false);

            // 隐藏新建按钮和设置按钮（多选模式下不需要）
            mMenuSet.setVisibility(View.GONE);
            mAddNewNote.setVisibility(View.GONE);

            // 加载自定义布局（包含全选/取消全选按钮）
            View customView = LayoutInflater.from(NotesListActivity.this).inflate(
                    R.layout.note_list_dropdown_menu, null);
            // 设置到操作栏
            mode.setCustomView(customView);

            // 创建下拉菜单对象
            mDropDownMenu = new DropdownMenu(NotesListActivity.this,
                    (Button) customView.findViewById(R.id.selection_menu),  // 触发按钮
                    R.menu.note_list_dropdown);  // 菜单资源

            // 设置下拉菜单项点击监听器
            mDropDownMenu.setOnDropdownMenuItemClickListener(
                    new PopupMenu.OnMenuItemClickListener() {
                        public boolean onMenuItemClick(MenuItem item) {
                            // 切换全选状态
                            // 如果当前是全选，则取消全选；否则全选
                            mNotesListAdapter.selectAll(!mNotesListAdapter.isAllSelected());
                            updateMenu();  // 更新菜单显示
                            return true;   // 消费事件
                        }
                    }
            );

            return true;  // 成功创建
        }

        /**
         * 更新菜单显示
         * 根据选中数量更新标题和全选按钮状态
         */
        private void updateMenu() {
            // 获取当前选中的数量
            int selectedCount = mNotesListAdapter.getSelectedCount();

            // 更新下拉菜单标题（例如："已选择 3 项"）
            // 从字符串资源获取格式，并传入数量参数
            String format = getResources().getString(R.string.menu_select_title, selectedCount);
            mDropDownMenu.setTitle(format);

            // 获取全选菜单项
            MenuItem item = mDropDownMenu.findItem(R.id.action_select_all);
            if (item != null) {
                // 根据当前状态更新菜单项
                if (mNotesListAdapter.isAllSelected()) {
                    // 当前是全选状态，显示"取消全选"
                    item.setChecked(true);
                    item.setTitle(R.string.menu_deselect_all);
                } else {
                    // 当前非全选状态，显示"全选"
                    item.setChecked(false);
                    item.setTitle(R.string.menu_select_all);
                }
            }
        }

        /**
         * 准备操作模式时调用
         * 在操作栏显示前调用，可用于动态修改菜单
         * 这里不需要特殊处理
         */
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            return false;  // 不需要刷新
        }

        /**
         * 操作栏菜单项被点击时调用
         * 这里调用现有的onMenuItemClick方法处理
         */
        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            // 调用现有的onMenuItemClick方法处理菜单项点击
            return onMenuItemClick(item);
        }

        /**
         * 操作栏销毁时调用
         * 这是多选模式的出口，负责清理所有状态和UI
         *
         * 清理流程：
         * 1. 清空操作模式引用
         * 2. 重置ListView选中状态
         * 3. 重置适配器为非多选模式
         * 4. 恢复新建和设置按钮
         * 5. 销毁所有ActionMode相关视图
         * 6. 刷新列表显示
         *
         * @param mode 操作模式实例
         */
        @Override
        public void onDestroyActionMode(ActionMode mode) {
            Log.d(TAG, "onDestroyActionMode 彻底清理");

            // 清空引用
            mActionMode = null;

            // 重置列表
            mNotesListView.clearChoices();
            mNotesListView.setChoiceMode(ListView.CHOICE_MODE_NONE);
            mNotesListView.setLongClickable(true);

            // 刷新适配器
            mNotesListAdapter.setChoiceMode(false);
            mNotesListAdapter.notifyDataSetChanged();

            // 恢复按钮
            mMenuSet.setVisibility(View.VISIBLE);
            mAddNewNote.setVisibility(View.VISIBLE);

            // 递归删除所有残留的ActionMode视图
            // 这是一个workaround，用于解决某些Android版本的ActionMode视图残留问题
            ViewGroup decor = (ViewGroup) getWindow().getDecorView();
            destroyActionModeViews(decor);

            // 刷新列表，清除选中样式
            mNotesListView.clearChoices();
            mNotesListView.invalidateViews();
        }

        /**
         * 递归删除所有ActionMode相关视图
         * 用于解决ActionMode视图残留导致的显示问题
         *
         * @param parent 父视图组
         */
        private void destroyActionModeViews(ViewGroup parent) {
            for (int i = parent.getChildCount() - 1; i >= 0; i--) {
                View child = parent.getChildAt(i);
                String name = child.getClass().getName();

                // 检查是否是ActionMode相关的视图
                if (name.contains("ActionMode")
                        || name.contains("ActionBarContext")
                        || name.contains("ActionMenuView")
                        || name.contains("SplitActionMenuView")) {

                    parent.removeView(child); // 直接移除
                } else if (child instanceof ViewGroup) {
                    // 递归处理子视图
                    destroyActionModeViews((ViewGroup) child);
                }
            }
        }

        /**
         * 外部调用：安全退出多选模式
         */
        public void finishActionMode() {
            if (mActionMode != null) {
                mActionMode.finish();
            }
        }

        /**
         * 列表项选中状态改变时调用
         *
         * @param mode     操作模式
         * @param position 位置
         * @param id       便签ID
         * @param checked  是否选中
         */
        public void onItemCheckedStateChanged(ActionMode mode, int position, long id,
                                              boolean checked) {
            // 更新适配器中的选中状态
            mNotesListAdapter.setCheckedItem(position, checked);
            // 更新菜单显示
            updateMenu();
        }

        /**
         * 菜单项点击处理
         * 处理删除和移动操作
         *
         * 支持的操作：
         * 1. 删除：删除所有选中的便签
         *    - 显示确认对话框
         *    - 执行批量删除
         *
         * 2. 移动：将选中的便签移动到其他文件夹
         *    - 查询所有可用的目标文件夹
         *    - 显示文件夹选择对话框
         *
         * @param item 被点击的菜单项
         * @return true表示已处理
         */
        @SuppressLint("NonConstantResourceId")
        public boolean onMenuItemClick(@NonNull MenuItem item) {
            // 检查是否有选中项，如果没有则提示
            if (mNotesListAdapter.getSelectedCount() == 0) {
                Toast.makeText(NotesListActivity.this,
                        getString(R.string.menu_select_none),  // "请先选择便签"
                        Toast.LENGTH_SHORT).show();
                return true;  // 消费事件，不执行后续操作
            }

            // 根据菜单项ID处理不同操作
            switch (item.getItemId()) {
                case R.id.delete:  // 删除操作
                    // 创建确认对话框
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    // 设置标题
                    builder.setTitle(getString(R.string.alert_title_delete));
                    // 设置图标为系统警告图标
                    builder.setIcon(android.R.drawable.ic_dialog_alert);
                    // 设置消息内容（包含选中数量）
                    builder.setMessage(getString(R.string.alert_message_delete_notes,
                            mNotesListAdapter.getSelectedCount()));
                    // 设置确定按钮
                    builder.setPositiveButton(android.R.string.ok,
                            new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface dialog, int which) {
                                    batchDelete();  // 执行批量删除
                                }
                            });
                    // 设置取消按钮
                    builder.setNegativeButton(android.R.string.cancel, null);
                    // 显示对话框
                    builder.show();
                    break;

                case R.id.move:  // 移动操作
                    // 查询所有目标文件夹，显示选择对话框
                    startQueryDestinationFolders();
                    break;

                default:
                    return false;  // 未处理的菜单项
            }
            return true;  // 已处理
        }
    }

    // ==================== 内部类：新建按钮触摸监听 ====================

    /**
     * "新建便签"按钮的触摸监听器
     *
     * 特殊功能：处理按钮透明区域的触摸事件穿透
     *
     * 背景：
     * - 按钮有一个倾斜的透明区域（左上到右下的渐变透明）
     * - 点击该区域应该触发后面的列表滚动
     * - 而不是新建便签
     *
     * 实现原理：
     * - 使用数学公式判断触摸点是否在透明区域
     * - 如果在透明区域，将事件分发给ListView
     * - 否则让按钮正常处理点击事件
     *
     * 注意：
     * - 这是一个UI设计师的特殊需求
     * - 如果按钮背景图改变，需要重新计算公式参数
     */
    private class NewNoteOnTouchListener implements OnTouchListener {

        /**
         * 触摸事件处理
         *
         * @param v     被触摸的视图
         * @param event 触摸事件对象
         * @return true表示已处理，false表示继续传递
         */
        public boolean onTouch(View v, MotionEvent event) {
            // 根据事件类型分别处理
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN: {  // 手指按下
                    // 获取屏幕显示信息
                    Display display = getWindowManager().getDefaultDisplay();
                    int screenHeight = display.getHeight();  // 屏幕高度
                    int newNoteViewHeight = mAddNewNote.getHeight();  // 按钮高度

                    // 计算按钮顶部在屏幕中的Y坐标
                    int start = screenHeight - newNoteViewHeight;
                    // 计算触摸事件相对于屏幕的Y坐标
                    int eventY = start + (int) event.getY();

                    /**
                     * 如果在子文件夹状态，需要减去标题栏高度
                     * 因为标题栏会占用一部分屏幕空间
                     */
                    if (mState == ListEditState.SUB_FOLDER) {
                        eventY -= mTitleBar.getHeight();
                        start -= mTitleBar.getHeight();
                    }

                    /**
                     * 透明区域事件分发
                     *
                     * 问题：按钮有一个倾斜的透明区域（左上到右下的渐变透明）
                     * 需求：点击透明区域时，事件应该传递给后面的ListView
                     *
                     * 解决方案：使用数学公式判断触摸点是否在透明区域
                     *
                     * 公式：y = -0.12x + 94
                     * - x: 触摸点相对于按钮左侧的X坐标
                     * - y: 透明区域的最大高度（像素）
                     * - 94: 透明区域的最大高度（左上角）
                     * - -0.12: 斜率（向右下方倾斜）
                     *
                     * 注意：如果按钮背景图改变，这个公式需要重新计算！
                     */
                    if (event.getY() < (event.getX() * (-0.12) + 94)) {
                        // 在透明区域内，需要分发事件给ListView

                        // 获取ListView的最后一个可见项（排除footer）
                        View view = mNotesListView.getChildAt(
                                mNotesListView.getChildCount() - 1 - mNotesListView.getFooterViewsCount()
                        );

                        // 判断ListView内容是否在按钮区域内
                        if (view != null && view.getBottom() > start
                                && (view.getTop() < (start + 94))) {
                            // 保存原始Y坐标
                            mOriginY = (int) event.getY();
                            // 设置分发Y坐标
                            mDispatchY = eventY;
                            // 修改事件坐标
                            event.setLocation(event.getX(), mDispatchY);
                            // 标记为分发状态
                            mDispatch = true;
                            // 将事件分发给ListView
                            return mNotesListView.dispatchTouchEvent(event);
                        }
                    }
                    break;
                }

                case MotionEvent.ACTION_MOVE: {  // 手指移动
                    // 如果处于分发状态，继续分发移动事件
                    if (mDispatch) {
                        // 计算Y坐标偏移量
                        mDispatchY += (int) event.getY() - mOriginY;
                        // 更新事件坐标
                        event.setLocation(event.getX(), mDispatchY);
                        // 分发给ListView
                        return mNotesListView.dispatchTouchEvent(event);
                    }
                    break;
                }

                default: {  // 其他事件（抬起、取消等）
                    // 如果处于分发状态，分发事件并结束分发
                    if (mDispatch) {
                        event.setLocation(event.getX(), mDispatchY);
                        mDispatch = false;  // 结束分发状态
                        return mNotesListView.dispatchTouchEvent(event);
                    }
                    break;
                }
            }
            // 不拦截事件，让按钮正常处理
            return false;
        }
    };

    // ==================== 数据库查询方法 ====================

    /**
     * 启动异步便签列表查询
     * 根据当前所在文件夹（根目录或子文件夹）使用不同的查询条件
     */
    private void startAsyncNotesListQuery() {
        // 选择查询条件：根目录使用特殊条件，其他使用普通条件
        String selection = (mCurrentFolderId == Notes.ID_ROOT_FOLDER)
                ? ROOT_FOLDER_SELECTION
                : NORMAL_SELECTION;

        mBackgroundQueryHandler.startQuery(
                FOLDER_NOTE_LIST_QUERY_TOKEN,  // 令牌
                null,                          // cookie
                Notes.CONTENT_NOTE_URI,        // 数据URI
                NoteItemData.PROJECTION,       // 查询列
                selection,                     // 条件
                new String[] { String.valueOf(mCurrentFolderId) },  // 参数
                NoteColumns.TYPE + " DESC," + NoteColumns.MODIFIED_DATE + " DESC"  // 排序
        );
    }

    // ==================== 内部类：后台查询处理器 ====================

    /**
     * 后台查询处理器
     * 继承AsyncQueryHandler，在后台线程执行数据库查询
     * 避免在主线程执行耗时操作导致界面卡顿（ANR）
     */
    @SuppressLint("HandlerLeak")
    private final class BackgroundQueryHandler extends AsyncQueryHandler {

        /**
         * 构造函数
         * @param contentResolver 内容解析器
         */
        public BackgroundQueryHandler(ContentResolver contentResolver) {
            super(contentResolver);
        }

        /**
         * 查询完成回调
         * 在后台查询完成后，在主线程调用
         *
         * @param token   查询令牌，区分不同查询
         * @param cookie  额外数据
         * @param cursor  查询结果游标
         */
        @Override
        protected void onQueryComplete(int token, Object cookie, Cursor cursor) {
            // 根据令牌处理不同查询结果
            switch (token) {
                case FOLDER_NOTE_LIST_QUERY_TOKEN:  // 便签列表查询完成
                    // 更新适配器数据，自动刷新ListView显示
                    mNotesListAdapter.changeCursor(cursor);
                    break;

                case FOLDER_LIST_QUERY_TOKEN:  // 文件夹列表查询完成
                    // 查询成功且有数据，显示文件夹选择菜单
                    if (cursor != null && cursor.getCount() > 0) {
                        showFolderListMenu(cursor);
                    } else {
                        // 查询失败，记录错误
                        Log.e(TAG, "Query folder failed");
                    }
                    break;

                default:
                    return;  // 未知令牌，忽略
            }
        }
    }

    /**
     * 显示文件夹列表菜单
     * 用于移动便签时选择目标文件夹
     *
     * @param cursor 包含文件夹数据的游标
     */
    private void showFolderListMenu(Cursor cursor) {
        // 创建对话框构建器
        AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
        // 设置标题
        builder.setTitle(R.string.menu_title_select_folder);

        // 创建文件夹列表适配器
        final FoldersListAdapter adapter = new FoldersListAdapter(this, cursor);

        // 设置适配器和点击监听器
        builder.setAdapter(adapter, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                DataUtils.batchMoveToFolder(
                        mContentResolver,
                        mNotesListAdapter.getSelectedItemIds(),  // 选中的便签
                        adapter.getItemId(which)                  // 目标文件夹
                );

                // 显示移动成功提示
                Toast.makeText(
                        NotesListActivity.this,
                        getString(R.string.format_move_notes_to_folder,
                                mNotesListAdapter.getSelectedCount(),      // 移动数量
                                adapter.getFolderName(NotesListActivity.this, which)),  // 目标文件夹名
                        Toast.LENGTH_SHORT
                ).show();

                // 结束多选模式
                mModeCallBack.finishActionMode();
            }
        });


        // 显示对话框
        builder.show();
    }

    // ==================== 业务操作方法 ====================

    /**
     * 创建新便签
     * 跳转到编辑页面
     */
    private void createNewNote() {
        // 创建意图，跳转到NoteEditActivity
        Intent intent = new Intent(this, NoteEditActivity.class);
        // 设置动作：插入或编辑
        intent.setAction(Intent.ACTION_INSERT_OR_EDIT);
        // 传递当前文件夹ID，新便签将创建在此文件夹中
        intent.putExtra(Notes.INTENT_EXTRA_FOLDER_ID, mCurrentFolderId);
        // 启动Activity，并期待返回结果
        this.startActivityForResult(intent, REQUEST_CODE_NEW_NODE);
    }

    /**
     * 批量删除便签
     * 使用AsyncTask在后台执行，避免阻塞主线程
     */
    @SuppressWarnings("deprecation")
    private void batchDelete() {
        // 创建异步任务
        new BatchDeleteAsyncTask(this).execute();
    }

    /**
     * 静态内部类：批量删除异步任务
     * 避免非静态内部类导致的内存泄漏
     */
    private static class BatchDeleteAsyncTask extends AsyncTask<Void, Void, HashSet<AppWidgetAttribute>> {
        
        private final WeakReference<NotesListActivity> activityRef;
        private final WeakReference<NotesListAdapter> adapterRef;
        private final WeakReference<ContentResolver> contentResolverRef;
        private final WeakReference<ModeCallback> modeCallbackRef;
        
        BatchDeleteAsyncTask(NotesListActivity activity) {
            this.activityRef = new WeakReference<>(activity);
            this.adapterRef = new WeakReference<>(activity.mNotesListAdapter);
            this.contentResolverRef = new WeakReference<>(activity.mContentResolver);
            this.modeCallbackRef = new WeakReference<>(activity.mModeCallBack);
        }

        /**
         * 后台执行（在子线程运行）
         * 执行耗时操作：数据库删除
         *
         * @param unused 无参数
         * @return 被删除便签关联的小部件集合
         */
        @Override
        protected HashSet<AppWidgetAttribute> doInBackground(Void... unused) {
            NotesListActivity activity = activityRef.get();
            NotesListAdapter adapter = adapterRef.get();
            ContentResolver contentResolver = contentResolverRef.get();
            
            if (activity == null || adapter == null || contentResolver == null) {
                return null;
            }
            
            // 获取选中便签关联的桌面小部件
            // 删除后需要更新这些小部件
            HashSet<AppWidgetAttribute> widgets = adapter.getSelectedWidget();

            // 判断是否处于同步模式
            if (!activity.isSyncMode()) {
                // 非同步模式：直接从数据库删除
                if (DataUtils.batchDeleteNotes(contentResolver,
                        adapter.getSelectedItemIds())) {
                    // 删除成功（无需特殊处理）
                } else {
                    Log.e(TAG, "Delete notes error, should not happens");
                }
            } else {
                // 同步模式：将便签移动到回收站文件夹
                // 而不是直接删除，以便同步到Google任务
                if (!DataUtils.batchMoveToFolder(contentResolver,
                        adapter.getSelectedItemIds(),
                        Notes.ID_TRASH_FOLER)) {  // 回收站文件夹ID
                    Log.e(TAG, "Move notes to trash folder error, should not happens");
                }
            }

            return widgets;  // 返回小部件集合，供onPostExecute使用
        }

        /**
         * 后台任务完成后在主线程调用
         * 用于更新UI（更新小部件、结束多选模式）
         *
         * @param widgets 小部件集合
         */
        @Override
        protected void onPostExecute(HashSet<AppWidgetAttribute> widgets) {
            NotesListActivity activity = activityRef.get();
            ModeCallback modeCallback = modeCallbackRef.get();
            
            if (activity == null || modeCallback == null) {
                return;
            }
            
            // 如果有关联的小部件，需要更新它们
            if (widgets != null) {
                for (AppWidgetAttribute widget : widgets) {
                    // 检查小部件是否有效
                    if (widget.widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                            && widget.widgetType != Notes.TYPE_WIDGET_INVALIDE) {
                        // 更新桌面小部件显示
                        activity.updateWidget(widget.widgetId, widget.widgetType);
                    }
                }
            }
            // 结束多选模式，恢复界面
            modeCallback.finishActionMode();
        }
    }


    /**
     * 删除单个文件夹
     *
     * @param folderId 要删除的文件夹ID
     */
    private void deleteFolder(long folderId) {
        // 安全检查：不能删除根文件夹
        if (folderId == Notes.ID_ROOT_FOLDER) {
            Log.e(TAG, "Wrong folder id, should not happen " + folderId);
            return;
        }

        // 创建ID集合（batchDeleteNotes需要集合参数）
        HashSet<Long> ids = new HashSet<Long>();
        ids.add(folderId);

        // 获取该文件夹内便签关联的小部件
        HashSet<AppWidgetAttribute> widgets =
                DataUtils.getFolderNoteWidget(mContentResolver, folderId);

        // 判断同步模式，决定是删除还是移动到回收站
        if (!isSyncMode()) {
            // 非同步模式：直接删除
            DataUtils.batchDeleteNotes(mContentResolver, ids);
        } else {
            // 同步模式：移动到回收站
            DataUtils.batchMoveToFolder(mContentResolver, ids, Notes.ID_TRASH_FOLER);
        }

        // 更新关联的小部件
        if (widgets != null) {
            for (AppWidgetAttribute widget : widgets) {
                if (widget.widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                        && widget.widgetType != Notes.TYPE_WIDGET_INVALIDE) {
                    updateWidget(widget.widgetId, widget.widgetType);
                }
            }
        }
    }

    /**
     * 打开便签编辑页面
     *
     * @param data 便签数据对象
     */
    private void openNode(NoteItemData data) {
        // 创建意图
        Intent intent = new Intent(this, NoteEditActivity.class);
        // 设置动作：查看
        intent.setAction(Intent.ACTION_VIEW);
        // 传递便签ID
        intent.putExtra(Intent.EXTRA_UID, data.getId());
        // 启动Activity，期待返回结果
        this.startActivityForResult(intent, REQUEST_CODE_OPEN_NODE);
    }

    /**
     * 打开文件夹
     * 进入文件夹内部，显示其中的便签
     *
     * @param data 文件夹数据对象
     */
    private void openFolder(NoteItemData data) {
        // 更新当前文件夹ID
        mCurrentFolderId = data.getId();

        // 重新查询该文件夹的内容
        startAsyncNotesListQuery();

        // 判断是否是通话记录文件夹（特殊处理）
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            // 通话记录文件夹状态
            mState = ListEditState.CALL_RECORD_FOLDER;
            // 隐藏设置按钮
            mMenuSet.setVisibility(View.GONE);
            // 隐藏新建按钮（不能在这里新建便签）
            mAddNewNote.setVisibility(View.GONE);

        } else {
            // 普通子文件夹状态
            mState = ListEditState.SUB_FOLDER;
        }

        // 设置标题栏文本
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            // 通话记录文件夹使用固定名称
            mTitleBar.setText(R.string.call_record_folder_name);
        } else {
            // 普通文件夹显示文件夹名称
            mTitleBar.setText(data.getSnippet());
        }

        // 显示标题栏
        mTitleBar.setVisibility(View.VISIBLE);
    }

    /**
     * 点击事件处理
     * 实现OnClickListener接口
     *
     * @param v 被点击的视图
     */
    public void onClick(View v) {
        // 根据视图ID判断是哪个按钮
        // 其他按钮不处理
        if (v.getId() == R.id.btn_new_note) {  // 新建便签按钮
            createNewNote();  // 创建新便签
        }
    }

    // ==================== 输入法控制方法 ====================

    /**
     * 显示软键盘
     */
    private void showSoftInput() {
        // 获取输入法管理器服务
        InputMethodManager inputMethodManager =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            // 强制显示软键盘
            inputMethodManager.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
        }
    }

    /**
     * 隐藏软键盘
     *
     * @param view 当前获取焦点的视图
     */
    private void hideSoftInput(View view) {
        InputMethodManager inputMethodManager =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        // 从指定视图的窗口令牌隐藏软键盘
        inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    // ==================== 文件夹对话框 ====================

    /**
     * 显示创建或修改文件夹对话框
     *
     * @param create true表示创建新文件夹，false表示修改现有文件夹
     */
    private void showCreateOrModifyFolderDialog(final boolean create) {
        // 创建对话框构建器
        final AlertDialog.Builder builder = new AlertDialog.Builder(this);

        // 加载自定义布局（包含输入框）
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_text, null);

        // 获取输入框控件
        final EditText etName = (EditText) view.findViewById(R.id.et_foler_name);

        // 显示软键盘，方便用户直接输入
        showSoftInput();

        // 根据是创建还是修改，设置不同的初始值和标题
        if (!create) {
            // 修改模式
            if (mFocusNoteDataItem != null) {
                // 显示当前文件夹名称
                etName.setText(mFocusNoteDataItem.getSnippet());
                builder.setTitle(getString(R.string.menu_folder_change_name));
            } else {
                // 数据异常
                Log.e(TAG, "The long click data item is null");
                return;
            }
        } else {
            // 创建模式
            etName.setText("");  // 清空输入框
            builder.setTitle(this.getString(R.string.menu_create_folder));
        }

        // 设置确定按钮（先不设置监听器，后面自定义处理）
        builder.setPositiveButton(android.R.string.ok, null);

        // 设置取消按钮
        builder.setNegativeButton(android.R.string.cancel,
                new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        hideSoftInput(etName);  // 隐藏软键盘
                    }
                }
        );

        // 创建并显示对话框
        final Dialog dialog = builder.setView(view).show();

        // 获取确定按钮，自定义点击处理（用于输入验证）
        final Button positive = (Button) dialog.findViewById(android.R.id.button1);

        // 设置确定按钮点击监听器
        positive.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                // 隐藏软键盘
                hideSoftInput(etName);

                // 获取输入的文件夹名称
                String name = etName.getText().toString();

                // 检查文件夹名称是否已存在
                if (DataUtils.checkVisibleFolderName(mContentResolver, name)) {
                    // 名称已存在，显示提示
                    Toast.makeText(NotesListActivity.this,
                            getString(R.string.folder_exist, name),
                            Toast.LENGTH_LONG).show();
                    // 选中输入的文本，方便用户修改
                    etName.setSelection(0, etName.length());
                    return;  // 不关闭对话框
                }

                // 修改模式
                if (!create) {
                    if (!TextUtils.isEmpty(name)) {
                        // 创建内容值对象，存储要更新的数据
                        ContentValues values = new ContentValues();
                        values.put(NoteColumns.SNIPPET, name);      // 文件夹名称
                        values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);  // 类型
                        values.put(NoteColumns.LOCAL_MODIFIED, 1);  // 标记为本地修改

                        // 执行更新操作
                        mContentResolver.update(
                                Notes.CONTENT_NOTE_URI,  // 更新URI
                                values,                  // 新值
                                NoteColumns.ID + "=?",   // WHERE条件
                                new String[] { String.valueOf(mFocusNoteDataItem.getId()) }  // 参数
                        );
                    }
                }
                // 创建模式
                else if (!TextUtils.isEmpty(name)) {
                    ContentValues values = new ContentValues();
                    values.put(NoteColumns.SNIPPET, name);
                    values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
                    // 插入新记录
                    mContentResolver.insert(Notes.CONTENT_NOTE_URI, values);
                }

                // 关闭对话框
                dialog.dismiss();
            }
        });

        // 初始状态：如果输入框为空，禁用确定按钮
        if (TextUtils.isEmpty(etName.getText())) {
            positive.setEnabled(false);
        }

        etName.addTextChangedListener(new TextWatcher() {
            // 文本变化前调用（不需要实现）
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            // 文本变化时调用
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 根据输入框内容启用/禁用确定按钮
                positive.setEnabled(!TextUtils.isEmpty(etName.getText()));
            }

            // 文本变化后调用（不需要实现）
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // ==================== 返回键处理 ====================

    /**
     * 返回键按下时调用
     * 根据当前状态决定是返回上级还是退出应用
     */
    @Override
    public void onBackPressed() {
        // 打印调试信息
        System.out.println("-------onBackPressed---00000");

        // 根据当前状态处理
        switch (mState) {
            case SUB_FOLDER:  // 在子文件夹中
                // 返回根目录
                mCurrentFolderId = Notes.ID_ROOT_FOLDER;
                mState = ListEditState.NOTE_LIST;
                // 重新查询根目录内容
                startAsyncNotesListQuery();
                // 隐藏标题栏（根目录不需要显示标题）
                mTitleBar.setVisibility(View.GONE);
                break;

            case CALL_RECORD_FOLDER:  // 在通话记录文件夹
                // 返回根目录
                mCurrentFolderId = Notes.ID_ROOT_FOLDER;
                mState = ListEditState.NOTE_LIST;
                // 恢复新建按钮和设置按钮（在通话记录文件夹被隐藏了）
                //mAddNewNote.setVisibility(View.VISIBLE);
                //mMenuSet.setVisibility(View.VISIBLE);
                mMenuSet.setVisibility(View.VISIBLE);
                mAddNewNote.setVisibility(View.VISIBLE);
                // 隐藏标题栏
                mTitleBar.setVisibility(View.GONE);
                // 重新查询
                startAsyncNotesListQuery();
                break;

            case NOTE_LIST:  // 在根目录
                // 打印调试信息
                System.out.println("-------onBackPressed---");
                // 调用父类方法，执行默认行为（退出应用）
                super.onBackPressed();
                break;

            default:
                break;
        }
    }

    // ==================== 小部件更新 ====================

    /**
     * 更新桌面小部件
     * 当便签内容变化时，需要更新显示该便签的小部件
     *
     * @param appWidgetId   小部件ID
     * @param appWidgetType 小部件类型（2x或4x）
     */
    private void updateWidget(int appWidgetId, int appWidgetType) {
        // 创建意图，发送小部件更新广播
        Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE);

        // 根据类型设置对应的Provider类
        if (appWidgetType == Notes.TYPE_WIDGET_2X) {
            intent.setClass(this, NoteWidgetProvider_2x.class);
        } else if (appWidgetType == Notes.TYPE_WIDGET_4X) {
            intent.setClass(this, NoteWidgetProvider_4x.class);
        } else {
            Log.e(TAG, "Unspported widget type");
            return;  // 未知类型，不处理
        }

        // 传递小部件ID数组（即使只有一个也要用数组）
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,
                new int[] { appWidgetId });

        // 发送广播，通知系统更新小部件
        sendBroadcast(intent);
        // 设置结果（用于某些特殊情况）
        setResult(RESULT_OK, intent);
    }

    // ==================== 上下文菜单（文件夹长按） ====================

    /**
     * 文件夹上下文菜单创建监听器
     * 当用户长按文件夹时显示菜单
     */
    private final OnCreateContextMenuListener mFolderOnCreateContextMenuListener =
            new OnCreateContextMenuListener() {

                public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {
                    // 确保有选中的数据
                    if (mFocusNoteDataItem != null) {
                        // 设置菜单标题为文件夹名称
                        menu.setHeaderTitle(mFocusNoteDataItem.getSnippet());

                        // 添加菜单项
                        menu.add(0, MENU_FOLDER_VIEW, 0, R.string.menu_folder_view);        // 查看
                        menu.add(0, MENU_FOLDER_DELETE, 0, R.string.menu_folder_delete);    // 删除
                        menu.add(0, MENU_FOLDER_CHANGE_NAME, 0, R.string.menu_folder_change_name);  // 改名
                    }
                }
            };

    /**
     * 上下文菜单关闭时调用
     */
    @Override
    public void onContextMenuClosed(@NonNull Menu menu) {
        // 清除监听器，防止影响其他项
        if (mNotesListView != null) {
            mNotesListView.setOnCreateContextMenuListener(null);
        }
        super.onContextMenuClosed(menu);
    }

    /**
     * 上下文菜单项被选中时调用
     *
     * @param item 被选中的菜单项
     * @return true表示已处理
     */
    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        // 安全检查
        if (mFocusNoteDataItem == null) {
            Log.e(TAG, "The long click data item is null");
            return false;
        }

        // 根据菜单项ID处理
        switch (item.getItemId()) {
            case MENU_FOLDER_VIEW:  // 查看文件夹
                openFolder(mFocusNoteDataItem);
                break;

            case MENU_FOLDER_DELETE:  // 删除文件夹
                // 创建确认对话框
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle(getString(R.string.alert_title_delete));
                builder.setIcon(android.R.drawable.ic_dialog_alert);  // 警告图标
                builder.setMessage(getString(R.string.alert_message_delete_folder));
                // 确定按钮
                builder.setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                deleteFolder(mFocusNoteDataItem.getId());  // 执行删除
                            }
                        });
                // 取消按钮
                builder.setNegativeButton(android.R.string.cancel, null);
                builder.show();
                break;

            case MENU_FOLDER_CHANGE_NAME:  // 修改文件夹名称
                showCreateOrModifyFolderDialog(false);  // false表示修改模式
                break;

            default:
                break;
        }

        return true;
    }

    // ==================== 选项菜单（右上角菜单） ====================

    /**
     * 准备选项菜单时调用
     * 每次菜单显示前都会调用，可以动态修改菜单内容
     *
     * @param menu 菜单对象
     * @return true表示显示菜单
     */
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // 清空现有菜单（因为不同状态菜单不同）
        menu.clear();

        // 根据当前状态加载不同的菜单
        if (mState == ListEditState.NOTE_LIST) {
            // 根目录状态：加载note_list菜单
            getMenuInflater().inflate(R.menu.note_list, menu);

            // 动态设置同步菜单项文本
            // 根据是否正在同步显示"同步"或"取消同步"
            menu.findItem(R.id.menu_sync).setTitle(
                    GTaskSyncService.isSyncing() ?
                            R.string.menu_sync_cancel : R.string.menu_sync
            );

        } else if (mState == ListEditState.SUB_FOLDER) {
            // 子文件夹状态
            getMenuInflater().inflate(R.menu.sub_folder, menu);

        } else if (mState == ListEditState.CALL_RECORD_FOLDER) {
            // 通话记录文件夹状态
            getMenuInflater().inflate(R.menu.call_record_folder, menu);

        } else {
            Log.e(TAG, "Wrong state:" + mState);
        }

        return true;  // 显示菜单
    }

    /**
     * 选项菜单项被选中时调用
     *
     * @param item 被选中的菜单项
     * @return true表示已处理
     */
    @SuppressLint("NonConstantResourceId")
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // 根据菜单项ID处理
        switch (item.getItemId()) {
            case R.id.menu_new_folder:  // 新建文件夹
                showCreateOrModifyFolderDialog(true);  // true表示创建模式
                break;

            case R.id.menu_export_text:  // 导出为文本
                exportNoteToText();
                break;

            case R.id.menu_sync:  // 同步
                if (isSyncMode()) {
                    // 已设置同步账户
                    if (TextUtils.equals(item.getTitle(), getString(R.string.menu_sync))) {
                        GTaskSyncService.startSync(this);  // 开始同步
                    } else {
                        GTaskSyncService.cancelSync(this);  // 取消同步
                    }
                } else {
                    // 未设置同步账户，打开设置页面
                    startPreferenceActivity();
                }
                break;

            case R.id.menu_setting:  // 设置
                startPreferenceActivity();
                break;

            case R.id.menu_new_note:  // 新建便签（菜单中的选项）
                createNewNote();
                break;

            case R.id.menu_search:  // 搜索
                onSearchRequested();  // 触发搜索
                break;

            default:
                break;
        }
        return true;
    }

    /**
     * 搜索请求
     */
    @Override
    public boolean onSearchRequested() {
        // 启动搜索
        startSearch(null, false, null, false);
        return true;
    }

    // ==================== 导出功能 ====================

    /**
     * 导出便签为文本文件
     * 保存到SD卡
     */
    @SuppressWarnings("deprecation")
    private void exportNoteToText() {
        // 获取备份工具单例
        final BackupUtils backup = BackupUtils.getInstance(NotesListActivity.this);

        // 创建异步任务执行导出
        new ExportNoteAsyncTask(this, backup).execute();
    }

    /**
     * 静态内部类：导出便签异步任务
     * 避免非静态内部类导致的内存泄漏
     */
    private static class ExportNoteAsyncTask extends AsyncTask<Void, Void, Integer> {
        
        private final WeakReference<NotesListActivity> activityRef;
        private final WeakReference<BackupUtils> backupRef;
        
        ExportNoteAsyncTask(NotesListActivity activity, BackupUtils backup) {
            this.activityRef = new WeakReference<>(activity);
            this.backupRef = new WeakReference<>(backup);
        }

        // 后台执行导出
        @Override
        protected Integer doInBackground(Void... unused) {
            BackupUtils backup = backupRef.get();
            return backup != null ? backup.exportToText() : BackupUtils.STATE_SYSTEM_ERROR;
        }

        // 导出完成后更新UI
        @Override
        protected void onPostExecute(Integer result) {
            NotesListActivity activity = activityRef.get();
            BackupUtils backup = backupRef.get();
            
            if (activity == null || backup == null) {
                return;
            }
            
            // 根据结果显示不同对话框
            if (result == BackupUtils.STATE_SD_CARD_UNMOUONTED) {
                // SD卡未挂载
                activity.showExportErrorDialog(
                        R.string.error_sdcard_unmounted);
            } else if (result == BackupUtils.STATE_SUCCESS) {
                // 导出成功
                AlertDialog.Builder builder = new AlertDialog.Builder(activity);
                builder.setTitle(R.string.success_sdcard_export);
                builder.setMessage(activity.getString(R.string.format_exported_file_location,
                        backup.getExportedTextFileName(),
                        backup.getExportedTextFileDir()));
                builder.setPositiveButton(android.R.string.ok, null);
                builder.show();
            } else if (result == BackupUtils.STATE_SYSTEM_ERROR) {
                // 系统错误
                activity.showExportErrorDialog(
                        R.string.error_sdcard_export);
            }
        }
    }
    
    /**
     * 辅助方法：显示错误对话框
     */
    @SuppressLint("ResourceType")
    private void showExportErrorDialog(int messageRes) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(2131820615);
        builder.setMessage(messageRes);
        builder.setPositiveButton(android.R.string.ok, null);
        builder.show();
    }

    // ==================== 同步相关 ====================

    /**
     * 判断是否处于同步模式
     * 即用户是否设置了Google账户进行同步
     *
     * @return true表示已启用同步
     */
    private boolean isSyncMode() {
        // 获取同步账户名称，如果不为空则表示启用了同步
        return !NotesPreferenceActivity.getSyncAccountName(this).trim().isEmpty();
    }

    /**
     * 启动设置页面
     */
    private void startPreferenceActivity() {
        // 如果有父Activity，从父Activity启动；否则从当前Activity启动
        Activity from = getParent() != null ? getParent() : this;
        Intent intent = new Intent(from, NotesPreferenceActivity.class);
        // startActivityIfNeeded：如果已经存在则不重复启动
        from.startActivityIfNeeded(intent, -1);
    }

    // ==================== 内部类：列表项点击监听 ====================

    /**
     * 列表项点击监听器
     * 处理用户点击便签或文件夹的事件
     */
    private class OnListItemClickListener implements OnItemClickListener {

        /**
         * 列表项被点击时调用
         *
         * @param parent   父视图（ListView）
         * @param view     被点击的项视图
         * @param position 位置索引
         * @param id       便签ID
         */
        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            // 确保是便签列表项
            if (view instanceof NotesListItem) {
                // 获取便签数据
                NoteItemData item = ((NotesListItem) view).getItemData();

                // 如果处于多选模式
                if (mNotesListAdapter.isInChoiceMode()) {
                    // 只能选中便签，不能选中文件夹
                    if (item.getType() == Notes.TYPE_NOTE) {
                        // 计算实际位置（减去HeaderView的数量）
                        position = position - mNotesListView.getHeaderViewsCount();
                        // 切换选中状态
                        mModeCallBack.onItemCheckedStateChanged(null, position, id,
                                !mNotesListAdapter.isSelectedItem(position));
                    }
                    return;  // 多选模式下不执行其他操作
                }

                // 根据当前状态处理
                switch (mState) {
                    case NOTE_LIST:  // 根目录
                        if (item.getType() == Notes.TYPE_FOLDER
                                || item.getType() == Notes.TYPE_SYSTEM) {
                            // 点击文件夹：打开
                            openFolder(item);
                        } else if (item.getType() == Notes.TYPE_NOTE) {
                            // 点击便签：编辑
                            openNode(item);
                        } else {
                            Log.e(TAG, "Wrong note type in NOTE_LIST");
                        }
                        break;

                    case SUB_FOLDER:  // 子文件夹
                    case CALL_RECORD_FOLDER:  // 通话记录文件夹
                        if (item.getType() == Notes.TYPE_NOTE) {
                            openNode(item);  // 只能打开便签
                        } else {
                            Log.e(TAG, "Wrong note type in SUB_FOLDER");
                        }
                        break;

                    default:
                        break;
                }
            }
        }
    }

    /**
     * 启动查询目标文件夹
     * 用于移动便签时选择目标文件夹
     */
    private void startQueryDestinationFolders() {
        // 基础查询条件：文件夹类型、不在回收站、不是当前文件夹
        String selection = NoteColumns.TYPE + "=? AND " +
                NoteColumns.PARENT_ID + "<>? AND " +
                NoteColumns.ID + "<>?";

        // 如果在子文件夹，还需要包括根目录作为可选目标
        selection = (mState == ListEditState.NOTE_LIST) ? selection:
                "(" + selection + ") OR (" + NoteColumns.ID + "=" + Notes.ID_ROOT_FOLDER + ")";

        // 启动异步查询
        mBackgroundQueryHandler.startQuery(
                FOLDER_LIST_QUERY_TOKEN,
                null,
                Notes.CONTENT_NOTE_URI,
                FoldersListAdapter.PROJECTION,
                selection,
                new String[] {
                        String.valueOf(Notes.TYPE_FOLDER),      // 类型：文件夹
                        String.valueOf(Notes.ID_TRASH_FOLER),   // 排除回收站
                        String.valueOf(mCurrentFolderId)        // 排除当前文件夹
                },
                NoteColumns.MODIFIED_DATE + " DESC"  // 按修改时间降序
        );
    }

    /**
     * 列表项长按事件
     * 实现OnItemLongClickListener接口
     *
     * @param parent   父视图
     * @param view     被长按的视图
     * @param position 位置
     * @param id       ID
     * @return true表示已处理
     */
    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
        // 确保是便签列表项
        if (view instanceof NotesListItem) {
            // 获取便签数据
            mFocusNoteDataItem = ((NotesListItem) view).getItemData();

            // 如果是便签类型且不在多选模式
            if (mFocusNoteDataItem.getType() == Notes.TYPE_NOTE
                    && !mNotesListAdapter.isInChoiceMode()) {

                // 启动操作模式（多选模式）
                if (mNotesListView.startActionMode(mModeCallBack) != null) {
                    // 选中当前项
                    mModeCallBack.onItemCheckedStateChanged(null, position, id, true);
                    // 触发触觉反馈（震动）
                    mNotesListView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                } else {
                    Log.e(TAG, "startActionMode fails");
                }

            } else if (mFocusNoteDataItem.getType() == Notes.TYPE_FOLDER) {
                // 如果是文件夹，设置上下文菜单监听器
                // 显示查看、删除、改名菜单
                mNotesListView.setOnCreateContextMenuListener(mFolderOnCreateContextMenuListener);
            }
        }
        return false;  // 继续传递事件
    }

    /**
     * 打开菜单（供XML布局中的按钮调用）
     *
     * @param view 被点击的视图
     */
    public void OnOpenMenu(View view) {
        openOptionsMenu();  // 打开选项菜单
    }
}