package com.exam.util;

/** 历史成绩、考试进度等数据文件读写失败时抛出。 */
public class DataAccessException extends ExamException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
