using System;
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;
using System.Web.Mvc;

namespace WatchStore.Models
{
    [Table("Products")]
    public class MProduct
    {
        [Key]
        [Required]
        public int ID { get; set; }

        [Required(ErrorMessage = "Vui lòng chọn nhập tên sản phẩm")]
        public string Name { get; set; }

        public string Slug { get; set; }

        [Required(ErrorMessage = "Vui lòng chọn loại sản phẩm")]
        public int CateID { get; set; }

        public string Image { get; set; }
        public string NewPromotion { get; set; }

        public int Installment { get; set; }
        public int? Discount { get; set; }

        [AllowHtml]
        [Required(ErrorMessage = "Vui lòng nhập chi tiết sản phẩm")]
        public string Detail { get; set; }

        [AllowHtml]
        [Required(ErrorMessage = "Vui lòng nhập mô tả sản phẩm")]
        public string Description { get; set; }

        [AllowHtml]
        public string Specification { get; set; }

        public double Price { get; set; }

        // ✅ Số lượng tồn kho
        public int Quantity { get; set; }

        public double ProPrice { get; set; }

        public string MetaKey { get; set; }
        public string MetaDesc { get; set; }

        public int Status { get; set; }
        public DateTime Created_at { get; set; }
        public int Created_by { get; set; }
        public DateTime Updated_at { get; set; }
        public int Updated_by { get; set; }

        public double ProRate { get; set; }
    }
}
