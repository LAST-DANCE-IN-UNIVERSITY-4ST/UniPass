package vn.unipass.service;

public interface SystemLogService {
    void log(String serviceName, String methodName, String logLevel, String message);
}
