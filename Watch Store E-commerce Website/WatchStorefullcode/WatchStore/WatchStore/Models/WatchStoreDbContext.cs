namespace WatchStore.Models
{
    using System;
    using System.Collections.Generic;
    using System.Data.Entity;
    using System.Linq;
    using System.Web;

    public class WatchStoreDbContext : DbContext
    {
        public WatchStoreDbContext() : base("name=StrC")
        {
            // Tắt tự động tạo DB, bắt buộc cho hosting
            Database.SetInitializer<WatchStoreDbContext>(null);
        }

        public virtual DbSet<MProduct> Products { get; set; }
        public virtual DbSet<MCategory> Categorys { get; set; }
        public virtual DbSet<MContact> Contacts { get; set; }
        public virtual DbSet<MMenu> Menus { get; set; }
        public virtual DbSet<MOrder> Orders { get; set; }
        public virtual DbSet<MOrderdetail> Orderdetails { get; set; }
        public virtual DbSet<MPost> Posts { get; set; }
        public virtual DbSet<MSlider> Sliders { get; set; }
        public virtual DbSet<MTopic> Topics { get; set; }
        public virtual DbSet<MUser> Users { get; set; }
        public virtual DbSet<MLink> Links { get; set; }
        public virtual DbSet<MRate> Rates { get; set; }

        // ✅ Thêm dòng này để hỗ trợ quản lý trạng thái đơn hàng
        public virtual DbSet<OrderStatus> OrderStatuses { get; set; }
    }
}
