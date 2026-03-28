/*
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.micode.notes.ui;

import android.content.Context;
import android.database.Cursor;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;

import net.micode.notes.data.Notes;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;


/**
 * 便签列表适配器。
 *
 * 除常规绑定外，还负责维护多选状态、统计可选便签数量、
 * 收集批量操作所需的 note id 与 widget 信息。
 */
public class NotesListAdapter extends CursorAdapter {
    /** 日志标签 */
    private static final String TAG = "NotesListAdapter";
    /** 上下文对象 */
    private Context mContext;
    /** 记录每个位置是否被选中：key为位置，value为是否选中 */
    private HashMap<Integer, Boolean> mSelectedIndex;
    /** 可选的便签数量（不包括文件夹等其他类型） */
    private int mNotesCount;
    /** 是否处于选择模式（多选模式） */
    private boolean mChoiceMode;

    /** 用于表示便签小部件属性的内部类 */
    public static class AppWidgetAttribute {
        /** 小部件ID */
        public int widgetId;
        /** 小部件类型 */
        public int widgetType;
    };

    /**
     * 构造函数
     * @param context 上下文对象
     */
    public NotesListAdapter(Context context) {
        super(context, null);
        mSelectedIndex = new HashMap<Integer, Boolean>();
        mContext = context;
        mNotesCount = 0;
    }

    /**
     * 创建新的列表项视图
     * @param context 上下文
     * @param cursor 数据游标
     * @param parent 父视图容器
     * @return 新创建的NotesListItem视图
     */
    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return new NotesListItem(context);
    }

    /**
     * 绑定数据到列表项视图
     * @param view 要绑定的视图
     * @param context 上下文
     * @param cursor 数据游标
     */
    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        if (view instanceof NotesListItem) {
            // 从游标创建NoteItemData对象
            NoteItemData itemData = new NoteItemData(context, cursor);
            // 绑定数据到视图，传递选择模式和当前选中状态
            ((NotesListItem) view).bind(context, itemData, mChoiceMode,
                    isSelectedItem(cursor.getPosition()));
        }
    }

    /**
     * 设置指定位置项的选中状态
     * @param position 列表中的位置
     * @param checked true表示选中，false表示取消选中
     */
    public void setCheckedItem(final int position, final boolean checked) {
        mSelectedIndex.put(position, checked);
        notifyDataSetChanged();
    }

    /**
     * 判断是否处于选择模式（多选模式）
     * @return true表示处于选择模式，false表示普通模式
     */
    public boolean isInChoiceMode() {
        return mChoiceMode;
    }

    /**
     * 设置选择模式
     * @param mode true进入选择模式，false退出选择模式
     */
    public void setChoiceMode(boolean mode) {
        mSelectedIndex.clear();
        mChoiceMode = mode;
    }

    /**
     * 全选或全不选所有便签（只针对便签类型，不包括文件夹等其他类型）
     * @param checked true表示全选，false表示全不选
     */
    public void selectAll(boolean checked) {
        Cursor cursor = getCursor();
        for (int i = 0; i < getCount(); i++) {
            if (cursor.moveToPosition(i)) {
                // 只对便签类型（TYPE_NOTE）进行选择操作
                if (NoteItemData.getNoteType(cursor) == Notes.TYPE_NOTE) {
                    setCheckedItem(i, checked);
                }
            }
        }
    }

    /**
     * 获取所有选中项的ID集合
     * @return 包含所有选中便签ID的HashSet
     */
    public HashSet<Long> getSelectedItemIds() {
        HashSet<Long> itemSet = new HashSet<Long>();
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Long id = getItemId(position);
                // 排除根文件夹ID，如果出现则记录日志但不添加到集合
                if (id == Notes.ID_ROOT_FOLDER) {
                    Log.d(TAG, "Wrong item id, should not happen");
                } else {
                    itemSet.add(id);
                }
            }
        }

        return itemSet;
    }

    /**
     * 获取所有选中小部件的属性集合
     * @return 包含所有选中小部件属性的HashSet，如果出现错误则返回null
     */
    public HashSet<AppWidgetAttribute> getSelectedWidget() {
        HashSet<AppWidgetAttribute> itemSet = new HashSet<AppWidgetAttribute>();
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Cursor c = (Cursor) getItem(position);
                if (c != null) {
                    AppWidgetAttribute widget = new AppWidgetAttribute();
                    NoteItemData item = new NoteItemData(mContext, c);
                    widget.widgetId = item.getWidgetId();
                    widget.widgetType = item.getWidgetType();
                    itemSet.add(widget);
                    /**
                     * 注意：不要在这里关闭游标，只有适配器可以关闭它
                     * Don't close cursor here, only the adapter could close it
                     */
                } else {
                    Log.e(TAG, "Invalid cursor");
                    return null;
                }
            }
        }
        return itemSet;
    }

    /**
     * 获取当前选中项的数量
     * @return 选中项的数量
     */
    public int getSelectedCount() {
        Collection<Boolean> values = mSelectedIndex.values();
        if (null == values) {
            return 0;
        }
        Iterator<Boolean> iter = values.iterator();
        int count = 0;
        // 遍历所有选中状态值，统计为true的数量
        while (iter.hasNext()) {
            if (true == iter.next()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 判断是否所有便签都被选中
     * @return true表示所有便签都被选中，false表示未全选
     */
    public boolean isAllSelected() {
        int checkedCount = getSelectedCount();
        // 需要同时满足两个条件：1) 有选中项 2) 选中项数量等于可选的便签总数
        return (checkedCount != 0 && checkedCount == mNotesCount);
    }

    /**
     * 检查指定位置是否被选中
     * @param position 要检查的位置
     * @return true表示该位置被选中，false表示未选中或位置不存在
     */
    public boolean isSelectedItem(final int position) {
        if (null == mSelectedIndex.get(position)) {
            return false;
        }
        return mSelectedIndex.get(position);
    }

    /**
     * 当数据内容变化时调用，重新计算可选的便签数量
     */
    @Override
    protected void onContentChanged() {
        super.onContentChanged();
        calcNotesCount();
    }

    /**
     * 更换数据游标时调用，重新计算可选的便签数量
     * @param cursor 新的数据游标
     */
    @Override
    public void changeCursor(Cursor cursor) {
        super.changeCursor(cursor);
        calcNotesCount();
    }

    /**
     * 计算可选的便签数量（排除文件夹等其他类型）
     * 遍历所有项，只统计类型为Notes.TYPE_NOTE的便签
     */
    private void calcNotesCount() {
        mNotesCount = 0;
        for (int i = 0; i < getCount(); i++) {
            Cursor c = (Cursor) getItem(i);
            if (c != null) {
                // 只统计便签类型（TYPE_NOTE），排除文件夹等其他类型
                if (NoteItemData.getNoteType(c) == Notes.TYPE_NOTE) {
                    mNotesCount++;
                }
            } else {
                Log.e(TAG, "Invalid cursor");
                return;
            }
        }
    }
}
