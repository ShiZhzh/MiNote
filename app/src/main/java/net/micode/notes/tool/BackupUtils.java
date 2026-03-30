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

package net.micode.notes.tool;

import android.content.Context;
import android.database.Cursor;
import android.os.Environment;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.Log;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.DataConstants;
import net.micode.notes.data.Notes.NoteColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;

/**
 * 备份工具类
 * <p>
 * 提供将笔记数据导出为文本文件的功能，支持导出文件夹、笔记内容和通话记录等数据。
 * 使用单例模式确保全局只有一个备份工具实例。
 * </p>
 * <p>
 * 导出文件保存在设备的Documents目录下，文件名格式为：notes_yyyyMMdd_HHmmss.txt
 * </p>
 * 
 * @author MiCode Open Source Community
 * @version 1.0
 */
public class BackupUtils {
    /** 日志标签 */
    private static final String TAG = "BackupUtils";
    
    /** 单例实例 */
    private static BackupUtils sInstance;

    /**
     * 获取BackupUtils的单例实例
     * 
     * @param context Android上下文
     * @return BackupUtils单例实例
     */
    public static synchronized BackupUtils getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new BackupUtils(context);
        }
        return sInstance;
    }

    /** 导出状态：SD卡未挂载 */
    public static final int STATE_SD_CARD_UNMOUONTED           = 0;
    /** 导出状态：备份文件不存在 */
    public static final int STATE_BACKUP_FILE_NOT_EXIST        = 1;
    /** 导出状态：数据已被破坏 */
    public static final int STATE_DATA_DESTROIED               = 2;
    /** 导出状态：系统错误 */
    public static final int STATE_SYSTEM_ERROR                 = 3;
    /** 导出状态：成功 */
    public static final int STATE_SUCCESS                      = 4;

    /** 文本导出器实例 */
    private TextExport mTextExport;

    /**
     * 私有构造函数
     * 
     * @param context Android上下文
     */
    private BackupUtils(Context context) {
        mTextExport = new TextExport(context);
    }

    /**
     * 检查外部存储是否可用
     * 
     * @return 如果外部存储已挂载且可写则返回true，否则返回false
     */
    private static boolean externalStorageAvailable() {
        return Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState());
    }

    /**
     * 将笔记数据导出为文本文件
     * 
     * @return 导出状态，参见STATE_*常量
     */
    public int exportToText() {
        return mTextExport.exportToText();
    }

    /**
     * 获取导出的文本文件名
     * 
     * @return 导出的文件名
     */
    public String getExportedTextFileName() {
        return mTextExport.mFileName;
    }

    /**
     * 获取导出的文本文件目录
     * 
     * @return 导出的文件目录
     */
    public String getExportedTextFileDir() {
        return mTextExport.mFileDirectory;
    }

    /**
     * 文本导出器内部类
     * <p>
     * 负责将笔记数据导出为格式化的文本文件，处理文件夹、笔记和通话记录等不同类型数据的导出逻辑。
     * 使用Android的ContentProvider查询数据，并按预定格式写入文本文件。
     * </p>
     */
    private static class TextExport {
        /** 笔记查询的列名数组 */
        private static final String[] NOTE_PROJECTION = {
                NoteColumns.ID,
                NoteColumns.MODIFIED_DATE,
                NoteColumns.SNIPPET,
                NoteColumns.TYPE
        };

        /** 笔记查询结果中ID列的索引 */
        private static final int NOTE_COLUMN_ID = 0;
        /** 笔记查询结果中修改日期列的索引 */
        private static final int NOTE_COLUMN_MODIFIED_DATE = 1;
        /** 笔记查询结果中摘要列的索引 */
        private static final int NOTE_COLUMN_SNIPPET = 2;

        /** 数据查询的列名数组 */
        private static final String[] DATA_PROJECTION = {
                DataColumns.CONTENT,
                DataColumns.MIME_TYPE,
                DataColumns.DATA1,
                DataColumns.DATA2,
                DataColumns.DATA3,
                DataColumns.DATA4,
        };

        /** 数据查询结果中内容列的索引 */
        private static final int DATA_COLUMN_CONTENT = 0;
        /** 数据查询结果中MIME类型列的索引 */
        private static final int DATA_COLUMN_MIME_TYPE = 1;
        /** 数据查询结果中通话日期列的索引 */
        private static final int DATA_COLUMN_CALL_DATE = 2;
        /** 数据查询结果中电话号码列的索引 */
        private static final int DATA_COLUMN_PHONE_NUMBER = 4;

        /** 导出文本的格式字符串数组 */
        private final String [] TEXT_FORMAT;
        
        /** 格式数组中文件夹名称格式的索引 */
        private static final int FORMAT_FOLDER_NAME          = 0;
        /** 格式数组中笔记日期格式的索引 */
        private static final int FORMAT_NOTE_DATE            = 1;
        /** 格式数组中笔记内容格式的索引 */
        private static final int FORMAT_NOTE_CONTENT         = 2;

        /** Android上下文 */
        private Context mContext;
        /** 导出的文件名 */
        private String mFileName;
        /** 导出的文件目录 */
        private String mFileDirectory;

        /**
         * TextExport构造函数
         * 
         * @param context Android上下文
         */
        public TextExport(Context context) {
            TEXT_FORMAT = context.getResources().getStringArray(R.array.format_for_exported_note);
            mContext = context;
            mFileName = "";
            mFileDirectory = "";
        }

        /**
         * 获取指定索引的格式字符串
         * 
         * @param id 格式索引（FORMAT_FOLDER_NAME、FORMAT_NOTE_DATE、FORMAT_NOTE_CONTENT）
         * @return 对应的格式字符串
         */
        private String getFormat(int id) {
            return TEXT_FORMAT[id];
        }

        /**
         * 将文件夹中的所有笔记导出为文本
         * 
         * @param folderId 文件夹ID
         * @param ps 输出流，用于写入文本内容
         */
        private void exportFolderToText(String folderId, PrintStream ps) {
            // 查询指定文件夹中的所有笔记
            Cursor notesCursor = mContext.getContentResolver().query(Notes.CONTENT_NOTE_URI,
                    NOTE_PROJECTION, NoteColumns.PARENT_ID + "=?", new String[] {folderId}, null);

            if (notesCursor != null) {
                if (notesCursor.moveToFirst()) {
                    do {
                        // 写入笔记的修改日期
                        ps.println(String.format(getFormat(FORMAT_NOTE_DATE), DateFormat.format(
                                mContext.getString(R.string.format_datetime_mdhm),
                                notesCursor.getLong(NOTE_COLUMN_MODIFIED_DATE))));
                        // 获取笔记ID并导出该笔记的内容
                        String noteId = notesCursor.getString(NOTE_COLUMN_ID);
                        exportNoteToText(noteId, ps);
                    } while (notesCursor.moveToNext());
                }
                notesCursor.close();
            }
        }

        /**
         * 将单个笔记的内容导出为文本
         * <p>
         * 根据笔记的MIME类型处理不同类型的笔记内容：
         * 1. 通话记录笔记：包含电话号码、通话日期和位置信息
         * 2. 普通笔记：包含文本内容
         * </p>
         * 
         * @param noteId 笔记ID
         * @param ps 输出流，用于写入文本内容
         */
        private void exportNoteToText(String noteId, PrintStream ps) {
            // 查询指定笔记的所有数据行
            Cursor dataCursor = mContext.getContentResolver().query(Notes.CONTENT_DATA_URI,
                    DATA_PROJECTION, DataColumns.NOTE_ID + "=?", new String[] {noteId}, null);

            if (dataCursor != null) {
                if (dataCursor.moveToFirst()) {
                    do {
                        String mimeType = dataCursor.getString(DATA_COLUMN_MIME_TYPE);
                        // 处理通话记录笔记
                        if (DataConstants.CALL_NOTE.equals(mimeType)) {
                            String phoneNumber = dataCursor.getString(DATA_COLUMN_PHONE_NUMBER);
                            long callDate = dataCursor.getLong(DATA_COLUMN_CALL_DATE);
                            String location = dataCursor.getString(DATA_COLUMN_CONTENT);

                            if (!TextUtils.isEmpty(phoneNumber)) {
                                ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), phoneNumber));
                            }
                            ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), DateFormat
                                    .format(mContext.getString(R.string.format_datetime_mdhm), callDate)));
                            if (!TextUtils.isEmpty(location)) {
                                ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), location));
                            }
                        } else if (DataConstants.NOTE.equals(mimeType)) {
                            // 处理普通文本笔记
                            String content = dataCursor.getString(DATA_COLUMN_CONTENT);
                            if (!TextUtils.isEmpty(content)) {
                                ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), content));
                            }
                        }
                    } while (dataCursor.moveToNext());
                }
                dataCursor.close();
            }
            // 在笔记之间添加分隔符
            try {
                ps.write(new byte[] {Character.LINE_SEPARATOR, Character.LETTER_NUMBER});
            } catch (IOException e) {
                Log.e(TAG, e.toString());
            }
        }

        /**
         * 执行文本导出操作
         * <p>
         * 主要导出流程：
         * 1. 检查外部存储是否可用
         * 2. 创建输出文件并获取打印流
         * 3. 导出所有非垃圾文件夹和通话记录文件夹中的笔记
         * 4. 导出所有根目录下的笔记（没有父文件夹的笔记）
         * 5. 关闭资源并返回导出状态
         * </p>
         * 
         * @return 导出状态，参见STATE_*常量
         */
        public int exportToText() {
            // 检查外部存储是否可用
            if (!externalStorageAvailable()) {
                Log.d(TAG, "Media was not mounted");
                return STATE_SD_CARD_UNMOUONTED;
            }

            // 获取输出打印流
            PrintStream ps = getExportToTextPrintStream();
            if (ps == null) {
                Log.e(TAG, "get print stream error");
                return STATE_SYSTEM_ERROR;
            }

            // 查询所有需要导出的文件夹：
            // 1. 类型为文件夹且不是垃圾文件夹
            // 2. 或者是通话记录文件夹
            Cursor folderCursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    NOTE_PROJECTION,
                    "(" + NoteColumns.TYPE + "=" + Notes.TYPE_FOLDER + " AND "
                            + NoteColumns.PARENT_ID + "<>" + Notes.ID_TRASH_FOLER + ") OR "
                            + NoteColumns.ID + "=" + Notes.ID_CALL_RECORD_FOLDER, null, null);

            if (folderCursor != null) {
                if (folderCursor.moveToFirst()) {
                    do {
                        String folderName = "";
                        // 判断是否为通话记录文件夹，使用对应的资源名称
                        if(folderCursor.getLong(NOTE_COLUMN_ID) == Notes.ID_CALL_RECORD_FOLDER) {
                            folderName = mContext.getString(R.string.call_record_folder_name);
                        } else {
                            folderName = folderCursor.getString(NOTE_COLUMN_SNIPPET);
                        }
                        // 写入文件夹名称（如果不为空）
                        if (!TextUtils.isEmpty(folderName)) {
                            ps.println(String.format(getFormat(FORMAT_FOLDER_NAME), folderName));
                        }
                        // 导出该文件夹中的所有笔记
                        String folderId = folderCursor.getString(NOTE_COLUMN_ID);
                        exportFolderToText(folderId, ps);
                    } while (folderCursor.moveToNext());
                }
                folderCursor.close();
            }

            // 查询所有根目录下的笔记（没有父文件夹的笔记）
            Cursor noteCursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    NOTE_PROJECTION,
                    NoteColumns.TYPE + "=" + Notes.TYPE_NOTE + " AND " + NoteColumns.PARENT_ID + "=0",
                    null, null);

            if (noteCursor != null) {
                if (noteCursor.moveToFirst()) {
                    do {
                        // 写入笔记的修改日期
                        ps.println(String.format(getFormat(FORMAT_NOTE_DATE), DateFormat.format(
                                mContext.getString(R.string.format_datetime_mdhm),
                                noteCursor.getLong(NOTE_COLUMN_MODIFIED_DATE))));
                        // 导出该笔记的内容
                        String noteId = noteCursor.getString(NOTE_COLUMN_ID);
                        exportNoteToText(noteId, ps);
                    } while (noteCursor.moveToNext());
                }
                noteCursor.close();
            }
            
            // 关闭输出流
            ps.close();

            return STATE_SUCCESS;
        }

        /**
         * 获取文本导出的打印流
         * <p>
         * 创建导出文件并返回对应的PrintStream，用于写入导出的文本内容。
         * 同时更新导出的文件名和目录信息。
         * </p>
         * 
         * @return 用于写入导出内容的PrintStream，如果创建失败则返回null
         */
        private PrintStream getExportToTextPrintStream() {
            // 生成导出文件
            File file = generateExportFile(mContext);
            if (file == null) {
                Log.e(TAG, "create file to exported failed");
                return null;
            }
            
            // 记录导出的文件名和目录
            mFileName = file.getName();
            mFileDirectory = file.getParentFile().getAbsolutePath();

            try {
                // 创建文件输出流和打印流
                FileOutputStream fos = new FileOutputStream(file);
                return new PrintStream(fos);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                return null;
            }
        }
    }

    // ====================== 修复在这里 ======================
    /**
     * 生成导出文件
     * <p>
     * 创建用于存储导出文本的文件，文件名包含时间戳以确保唯一性。
     * 文件保存在设备的Documents目录下，如果该目录不存在则创建。
     * 如果无法访问Documents目录，则使用应用的外部文件目录。
     * </p>
     * 
     * @param context Android上下文
     * @return 创建的导出文件，如果创建失败则返回null
     */
    private static File generateExportFile(Context context) {
        try {
            // 获取Documents目录，如果不可用则使用应用的外部文件目录
            File dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (dir == null) dir = context.getExternalFilesDir(null);

            // 生成包含时间戳的文件名：notes_yyyyMMdd_HHmmss.txt
            String fileName = "notes_" + DateFormat.format("yyyyMMdd_HHmmss", System.currentTimeMillis()) + ".txt";
            File file = new File(dir, fileName);

            // 确保目录和文件存在
            if (!dir.exists()) dir.mkdirs();
            if (!file.exists()) file.createNewFile();

            return file;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}