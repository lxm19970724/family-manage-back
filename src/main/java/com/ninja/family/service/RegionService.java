package com.ninja.family.service;

import com.ninja.family.entity.Member;
import com.ninja.family.mapper.MemberMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** 省市区县校验。地区树从资源 region-tree.json 加载；校验省/市/区三级父子关系。 */
@Service
@RequiredArgsConstructor
public class RegionService {
    private final MemberMapper memberMapper;

    @Data
    public static class RegionNode {
        private String name;
        private List<RegionNode> children;
    }

    private volatile List<RegionNode> tree;

    public List<RegionNode> tree() {
        if (tree == null) {
            synchronized (this) {
                if (tree == null) {
                    try (var in = getClass().getResourceAsStream("/region-tree.json")) {
                        if (in == null) { tree = List.of(); }
                        else {
                            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                            tree = om.readValue(in, new com.fasterxml.jackson.core.type.TypeReference<List<RegionNode>>() {});
                        }
                    } catch (Exception e) {
                        tree = List.of();
                    }
                }
            }
        }
        return tree;
    }

    public boolean isValid(String province, String city, String district) {
        if (province == null || province.isBlank() || city == null || city.isBlank() || district == null || district.isBlank()) return false;
        RegionNode p = tree().stream().filter(n -> province.equals(n.getName())).findFirst().orElse(null);
        if (p == null || p.getChildren() == null) return false;
        RegionNode c = p.getChildren().stream().filter(n -> city.equals(n.getName())).findFirst().orElse(null);
        if (c == null || c.getChildren() == null) return false;
        return c.getChildren().stream().anyMatch(n -> district.equals(n.getName()));
    }

    @Transactional
    public boolean updateMyRegion(String tenantId, String memberId, String province, String city, String district) {
        if (!isValid(province, city, district)) return false;
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        m.setProvince(province);
        m.setCity(city);
        m.setDistrict(district);
        if (m.getSource() != null) {
            m.getSource().put("province", "synthetic");
            m.getSource().put("city", "synthetic");
            m.getSource().put("district", "synthetic");
        }
        memberMapper.updateById(m);
        return true;
    }
}
