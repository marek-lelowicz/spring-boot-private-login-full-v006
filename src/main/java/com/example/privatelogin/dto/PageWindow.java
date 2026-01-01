package com.example.privatelogin.dto;

import lombok.Value;
import java.util.ArrayList;
import java.util.List;

@Value
public class PageWindow {
    List<Integer> pageNumbers;
    boolean hasLeftEllipsis;
    boolean hasRightEllipsis;

    public static PageWindow of(int currentPage, int totalPages, int maxVisible) {
        if (totalPages <= 0) {
            return new PageWindow(List.of(), false, false);
        }
        int half = maxVisible / 2;
        int start = Math.max(1, currentPage - half);
        int end = Math.min(totalPages, start + maxVisible - 1);
        start = Math.max(1, end - maxVisible + 1);

        List<Integer> nums = new ArrayList<>();
        for (int i = start; i <= end; i++) nums.add(i);

        boolean leftEllipsis = start > 1;
        boolean rightEllipsis = end < totalPages;
        return new PageWindow(nums, leftEllipsis, rightEllipsis);
    }
}
