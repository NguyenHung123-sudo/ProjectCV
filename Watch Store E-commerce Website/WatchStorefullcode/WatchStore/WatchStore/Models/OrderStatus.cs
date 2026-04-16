using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace WatchStore.Models
{
    [Table("OrderStatuses")]
    public class OrderStatus
    {
        [Key]
        public int Id { get; set; }

        [Required]
        [StringLength(100)]
        public string Name { get; set; }  // Ví dụ: "Chờ xử lý", "Đang giao", "Hoàn thành"
    }
}
