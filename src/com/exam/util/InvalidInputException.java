package com.exam.util;

/** 用户输入不合法时抛出，例如姓名超长、抽题数量越界。 */
public class InvalidInputException extends ExamException {

    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
