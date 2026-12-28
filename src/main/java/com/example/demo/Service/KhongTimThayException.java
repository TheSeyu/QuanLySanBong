package com.example.demo.Service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Không có dữ liệu, hoặc dữ liệu không thuộc về người đang yêu cầu. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class KhongTimThayException extends RuntimeException {}
