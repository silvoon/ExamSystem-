package com.exam.util;

/** 题库文件格式错误或题库内容不完整时抛出。 */
public class QuestionBankException extends ExamException {

    private static final long serialVersionUID = 1L;

    public QuestionBankException(String message) {
        super(message);
    }

    public QuestionBankException(String message, Throwable cause) {
        super(message, cause);
    }
}
