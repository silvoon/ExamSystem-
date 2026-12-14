package com.exam.util;

/**
 * 业务异常基类。所有可预期的错误（输入不合法、题库损坏、文件读写失败）
 * 都以受检异常的形式抛出，由控制台或图形界面统一转换为友好提示。
 */
public class ExamException extends Exception {

    private static final long serialVersionUID = 1L;

    public ExamException(String message) {
        super(message);
    }

    public ExamException(String message, Throwable cause) {
        super(message, cause);
    }
}
