package com.artexhibit.dao;

import com.artexhibit.config.DBConnection;
import com.artexhibit.exception.DatabaseException;
import com.artexhibit.model.Order;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO {

    public boolean placeOrder(int buyerId, int artworkId) throws DatabaseException {
        String updateArtwork = "UPDATE artworks SET status = 'SOLD' "
                + "WHERE art_id = ? AND status = 'AVAILABLE'";
        String selectPrice = "SELECT price FROM artworks WHERE art_id = ?";
        String insertOrder = "INSERT INTO orders (buyer_id, artwork_id, amount, payment_status) "
                + "VALUES (?, ?, ?, 'PENDING')";

        try (Connection con = DBConnection.getInstance().getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(updateArtwork)) {
                    ps.setInt(1, artworkId);
                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }

                BigDecimal amount;
                try (PreparedStatement ps = con.prepareStatement(selectPrice)) {
                    ps.setInt(1, artworkId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Artwork disappeared during checkout.");
                        }
                        amount = rs.getBigDecimal("price");
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(insertOrder)) {
                    ps.setInt(1, buyerId);
                    ps.setInt(2, artworkId);
                    ps.setBigDecimal(3, amount);
                    ps.executeUpdate();
                }

                con.commit();
                return true;
            } catch (SQLException e) {
                try {
                    con.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw new DatabaseException("Error placing order.", e);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error opening checkout transaction.", e);
        }
    }

    public List<Order> getOrdersByBuyer(int buyerId) throws DatabaseException {
        String sql = "SELECT * FROM orders WHERE buyer_id = ? ORDER BY order_date DESC";
        List<Order> orders = new ArrayList<>();

        try (Connection con = DBConnection.getInstance().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, buyerId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapOrder(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching buyer orders.", e);
        }
        return orders;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setOrderId(rs.getInt("order_id"));
        order.setBuyerId(rs.getInt("buyer_id"));
        order.setArtworkId(rs.getInt("artwork_id"));
        order.setOrderDate(rs.getString("order_date"));
        order.setAmount(rs.getBigDecimal("amount"));
        order.setPaymentStatus(rs.getString("payment_status"));
        return order;
    }
}
