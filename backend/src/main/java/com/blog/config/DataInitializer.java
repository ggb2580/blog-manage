package com.blog.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Value;
import com.blog.entity.Category;
import com.blog.entity.Tag;
import com.blog.entity.User;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import com.blog.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin-default-password:admin123456}")
    private String adminDefaultPassword;

    @Override
    public void run(String... args) {
        initAdminUser();
        initCategories();
        initTags();
    }

    private void initAdminUser() {
        long count = userMapper.selectCount(new LambdaQueryWrapper<>());
        if (count > 0) {
            log.info("管理员用户已存在，跳过初始化");
            return;
        }

        if (adminDefaultPassword == null || adminDefaultPassword.isBlank()) {
            log.error("未配置 app.admin-default-password，跳过创建默认管理员。请设置 ADMIN_DEFAULT_PASSWORD 环境变量后重启，或手动初始化 users 表");
            return;
        }

        User admin = new User();
        admin.setUsername("admin");
        admin.setPasswordHash(passwordEncoder.encode(adminDefaultPassword));
        admin.setNickname("管理员");
        admin.setRole("admin");
        admin.setBio("个人博客管理员");
        userMapper.insert(admin);
        // 不在日志中打印明文密码
        log.info("管理员用户创建成功（用户名：admin，密码取自配置 app.admin-default-password）");
    }

    private void initCategories() {
        long count = categoryMapper.selectCount(new LambdaQueryWrapper<>());
        if (count > 0) {
            log.info("分类数据已存在，跳过初始化");
            return;
        }

        List<Category> categories = List.of(
                createCategory("技术", "tech", 0),
                createCategory("随笔", "essay", 1),
                createCategory("阅读笔记", "reading", 2),
                createCategory("项目总结", "project", 3),
                createCategory("生活记录", "life", 4)
        );

        for (Category c : categories) {
            categoryMapper.insert(c);
        }
        log.info("默认分类创建成功：{}", categories.size() + " 个");
    }

    private void initTags() {
        long count = tagMapper.selectCount(new LambdaQueryWrapper<>());
        if (count > 0) {
            log.info("标签数据已存在，跳过初始化");
            return;
        }

        List<Tag> tags = List.of(
                createTag("Java", "java"),
                createTag("Spring Boot", "spring-boot"),
                createTag("Vue", "vue"),
                createTag("数据库", "database"),
                createTag("前端", "frontend"),
                createTag("后端", "backend"),
                createTag("DevOps", "devops"),
                createTag("读书", "reading"),
                createTag("开源", "open-source"),
                createTag("效率工具", "tools")
        );

        for (Tag t : tags) {
            tagMapper.insert(t);
        }
        log.info("默认标签创建成功：{}", tags.size() + " 个");
    }

    private Category createCategory(String name, String slug, int sortOrder) {
        Category c = new Category();
        c.setName(name);
        c.setSlug(slug);
        c.setSortOrder(sortOrder);
        return c;
    }

    private Tag createTag(String name, String slug) {
        Tag t = new Tag();
        t.setName(name);
        t.setSlug(slug);
        return t;
    }
}
