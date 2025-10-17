package tekniker.dataspace.connector.data.plane.ws.filter;

import java.io.IOException;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

public class ForwardedProtoFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String proto = httpRequest.getHeader("X-Forwarded-Proto");

        if ("https".equalsIgnoreCase(proto)) {

            HttpServletRequestWrapper wrappedRequest = new HttpServletRequestWrapper(httpRequest) {
               
                @Override
                public String getScheme() {
                    return "https";
                }

                @Override
                public StringBuffer getRequestURL() {
                    StringBuffer url = super.getRequestURL();
                    int index = url.indexOf("://");
                    if (index != -1) {
                        return new StringBuffer("https" + url.substring(index));
                    }

                    return url;
                }
            };
            chain.doFilter(wrappedRequest, response);

        } else {
            chain.doFilter(request, response);
        }
    }

}
