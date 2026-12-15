package com.exchange.security.filter;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.exchange.security.service.AccountLoginSessionService;

import cn.dev33.satoken.config.SaTokenConfig;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * 记录账号登录会话的最后访问时间（最后一次调用接口的时间）。
 * <p>
 * 直接读取请求头中的 token，不依赖 Sa-Token 上下文与 Filter 执行顺序；写入带 60 秒节流，异常只记日志。
 */
@Slf4j
@Component
public class AccountLoginSessionAccessFilter extends OncePerRequestFilter {

	@Autowired
	private SaTokenConfig saTokenConfig;

	@Autowired
	private AccountLoginSessionService accountLoginSessionService;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		try {
			System.out.println(request.getRequestURL());
			if (!HttpMethod.OPTIONS.matches(request.getMethod())) {
				String token = request.getHeader(saTokenConfig.getTokenName());
				if (StrUtil.isNotBlank(token)) {
					accountLoginSessionService.touchLastAccessTime(token);
				}
			}
		} catch (Exception e) {
			log.error("记录会话最后访问时间失败, err={}", e.toString());
		}
		filterChain.doFilter(request, response);
	}
}
