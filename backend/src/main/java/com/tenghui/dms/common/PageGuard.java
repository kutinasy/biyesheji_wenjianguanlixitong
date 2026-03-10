package com.tenghui.dms.common;

public final class PageGuard {

    private static final long MIN_PAGE_NO = 1L;
    private static final long MIN_PAGE_SIZE = 1L;
    private static final long MAX_PAGE_SIZE = 200L;

    private PageGuard() {
    }

    public static void validate(long pageNo, long pageSize) {
        if (pageNo < MIN_PAGE_NO) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "pageNo必须>=1");
        }
        if (pageSize < MIN_PAGE_SIZE || pageSize > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "pageSize必须在1~200之间");
        }
    }
}
