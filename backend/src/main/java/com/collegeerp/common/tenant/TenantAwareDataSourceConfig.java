package com.collegeerp.common.tenant;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.io.Closeable;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

@Configuration
public class TenantAwareDataSourceConfig {

    @Bean
    public static BeanPostProcessor tenantDataSourcePostProcessor() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                if ("dataSource".equals(beanName) && bean instanceof DataSource ds
                        && !(bean instanceof TenantAwareDataSource)) {
                    return new TenantAwareDataSource(ds);
                }
                return bean;
            }
        };
    }

    private static final class TenantAwareDataSource extends DelegatingDataSource implements DisposableBean {

        private TenantAwareDataSource(DataSource targetDataSource) {
            super(targetDataSource);
        }

        @Override
        public Connection getConnection() throws SQLException {
            return wrapConnection(super.getConnection());
        }

        @Override
        public Connection getConnection(String username, String password) throws SQLException {
            return wrapConnection(super.getConnection(username, password));
        }

        private Connection wrapConnection(Connection target) {
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] { Connection.class },
                    new TenantConnectionHandler(target));
        }

        @Override
        public void destroy() throws IOException {
            if (getTargetDataSource() instanceof Closeable closeable) {
                closeable.close();
            }
        }
    }

    private static final class TenantConnectionHandler implements InvocationHandler {

        private final Connection target;
        private boolean tenantApplied = false;

        private TenantConnectionHandler(Connection target) {
            this.target = target;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();

            if (!tenantApplied && ("createStatement".equals(name)
                    || "prepareStatement".equals(name)
                    || "prepareCall".equals(name))) {
                applyTenantContext();
                tenantApplied = true;
            } else if ("commit".equals(name) || "rollback".equals(name)) {
                tenantApplied = false;
            }

            try {
                return method.invoke(target, args);
            } catch (InvocationTargetException ex) {
                throw ex.getTargetException();
            }
        }

        private void applyTenantContext() throws SQLException {
            UUID collegeId = TenantContext.getCollegeId();
            String tenantValue = (collegeId != null) ? collegeId.toString() : "";
            try (PreparedStatement ps = target.prepareStatement(
                    "SELECT set_config('app.current_college_id', ?, true)")) {
                ps.setString(1, tenantValue);
                ps.execute();
            }
        }
    }
}